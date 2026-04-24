package com.qls.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qls.config.AppConfig;
import com.qls.model.LeaderboardEntry;
import com.qls.model.SubmissionResult;
import com.qls.util.HttpClientUtil;
import com.qls.util.RetryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class SubmissionService {

    private static final Logger logger = LoggerFactory.getLogger(SubmissionService.class);

    private final AppConfig config;
    private final HttpClientUtil httpClient;
    private final ObjectMapper objectMapper;

    private final AtomicBoolean submitted = new AtomicBoolean(false);

    public SubmissionService(AppConfig config, HttpClientUtil httpClient) {
        this.config = config;
        this.httpClient = httpClient;
        this.objectMapper = new ObjectMapper();
    }

    public SubmissionResult submit(List<LeaderboardEntry> leaderboard) {

        // Idempotency Guard: Guarantees the HTTP POST is executed exactly once,
        // even if submit() is called concurrently by multiple threads.
        if (!submitted.compareAndSet(false, true)) {
            logger.warn("⚠ Submission already completed — ignoring duplicate submit call");
            return null;
        }

        logger.info("═══════════════════════════════════════════════════════════");
        logger.info("  Submitting leaderboard ({} participants)", leaderboard.size());
        logger.info("═══════════════════════════════════════════════════════════");

        String jsonBody = buildSubmissionJson(leaderboard);
        logger.debug("Submission payload: {}", jsonBody);

        try {
            SubmissionResult result = RetryUtil.executeWithRetry(
                    () -> {
                        String responseBody = httpClient.post(config.buildSubmitUrl(), jsonBody);
                        return parseResult(responseBody);
                    },
                    "Leaderboard-Submission",
                    config.getSubmissionMaxRetries() + 1,
                    config.getRetryInitialDelayMs(),
                    config.getRetryBackoffMultiplier()
            );

            logResult(result);
            return result;

        } catch (Exception e) {
            logger.error("✗ Submission failed after all retries: {}", e.getMessage());

            submitted.set(false);
            throw new RuntimeException("Leaderboard submission failed", e);
        }
    }

    private String buildSubmissionJson(List<LeaderboardEntry> leaderboard) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("regNo", config.getRegNo());

            ArrayNode leaderboardArray = root.putArray("leaderboard");
            for (LeaderboardEntry entry : leaderboard) {
                ObjectNode entryNode = leaderboardArray.addObject();
                entryNode.put("participant", entry.getParticipant());
                entryNode.put("totalScore", entry.getTotalScore());
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("Failed to build submission JSON", e);
        }
    }

    private SubmissionResult parseResult(String responseBody) {
        try {
            return objectMapper.readValue(responseBody, SubmissionResult.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse submission response: " + responseBody, e);
        }
    }

    private void logResult(SubmissionResult result) {
        logger.info("");
        logger.info("╔══════════════════════════════════════════════════╗");
        logger.info("║              SUBMISSION RESULT                  ║");
        logger.info("╠══════════════════════════════════════════════════╣");
        logger.info("║  RegNo:          {}                             ", String.format("%-29s", result.getRegNo()));
        logger.info("║  Total Polls:    {}                             ", String.format("%-29d", result.getTotalPollsMade()));
        logger.info("║  Attempt Count:  {}                             ", String.format("%-29d", result.getAttemptCount()));
        logger.info("║  Submitted:      {}                             ", String.format("%-29d", result.getSubmittedTotal()));
        logger.info("╚══════════════════════════════════════════════════╝");
        logger.info("");
    }

    public boolean isSubmitted() {
        return submitted.get();
    }
}
