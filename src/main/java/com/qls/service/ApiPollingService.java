package com.qls.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qls.config.AppConfig;
import com.qls.model.PollResponse;
import com.qls.util.HttpClientUtil;
import com.qls.util.RetryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Executes API polls with a mandatory 5-second delay to comply with rate limits.
 * Wraps each HTTP request in an exponential backoff strategy to tolerate transient network errors.
 */
public class ApiPollingService {

    private static final Logger logger = LoggerFactory.getLogger(ApiPollingService.class);

    private final AppConfig config;
    private final HttpClientUtil httpClient;
    private final ObjectMapper objectMapper;

    public ApiPollingService(AppConfig config, HttpClientUtil httpClient) {
        this.config = config;
        this.httpClient = httpClient;
        this.objectMapper = new ObjectMapper();
    }

    public List<PollResponse> pollAll() {
        int pollCount = config.getPollCount();
        int delaySeconds = config.getPollDelaySeconds();
        List<PollResponse> responses = new ArrayList<>(pollCount);

        logger.info("═══════════════════════════════════════════════════════════");
        logger.info("  Starting API polling — {} polls with {}s delay", pollCount, delaySeconds);
        logger.info("═══════════════════════════════════════════════════════════");

        for (int i = 0; i < pollCount; i++) {
            if (i > 0) {
                logger.info("⏳ Waiting {}s before next poll...", delaySeconds);
                sleep(delaySeconds);
            }

            PollResponse response = executePoll(i);
            if (response != null) {
                responses.add(response);
                logger.info("✓ Poll {}/{} — received {} events (setId={})",
                        i + 1, pollCount, response.getEvents().size(), response.getSetId());
            } else {
                logger.warn("✗ Poll {}/{} — no data received (skipping)", i + 1, pollCount);
            }
        }

        int totalRawEvents = responses.stream()
                .mapToInt(r -> r.getEvents().size())
                .sum();
        logger.info("═══════════════════════════════════════════════════════════");
        logger.info("  Polling complete — {} responses, {} total raw events",
                responses.size(), totalRawEvents);
        logger.info("═══════════════════════════════════════════════════════════");

        return Collections.unmodifiableList(responses);
    }

    private PollResponse executePoll(int pollIndex) {
        String url = config.buildPollUrl(pollIndex);
        String operationName = "Poll-" + pollIndex;

        try {
            return RetryUtil.executeWithRetry(
                    () -> {
                        String responseBody = httpClient.get(url);
                        return parseResponse(responseBody, pollIndex);
                    },
                    operationName,
                    config.getRetryMaxAttempts(),
                    config.getRetryInitialDelayMs(),
                    config.getRetryBackoffMultiplier()
            );
        } catch (Exception e) {
            logger.error("Failed to execute poll {} after all retries: {}", pollIndex, e.getMessage());
            return null;
        }
    }

    private PollResponse parseResponse(String responseBody, int pollIndex) {
        try {
            PollResponse response = objectMapper.readValue(responseBody, PollResponse.class);
            logger.debug("Parsed poll {} response: {}", pollIndex, response);
            return response;
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse poll " + pollIndex + " response: " + e.getMessage(), e);
        }
    }

    private void sleep(int seconds) {
        try {
            TimeUnit.SECONDS.sleep(seconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Polling interrupted during delay", e);
        }
    }
}
