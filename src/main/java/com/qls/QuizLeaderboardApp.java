package com.qls;

import com.qls.config.AppConfig;
import com.qls.model.LeaderboardEntry;
import com.qls.model.PollResponse;
import com.qls.model.QuizEvent;
import com.qls.model.SubmissionResult;
import com.qls.service.*;
import com.qls.util.HttpClientUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Central Orchestrator: Coordinates the 6 phases of the pipeline.
 * Decouples business logic into independent services to maintain modularity and testability.
 */
public class QuizLeaderboardApp {

    private static final Logger logger = LoggerFactory.getLogger(QuizLeaderboardApp.class);

    public static void main(String[] args) {
        long startTime = System.currentTimeMillis();

        logger.info("");
        logger.info("╔══════════════════════════════════════════════════════════╗");
        logger.info("║       QUIZ LEADERBOARD SYSTEM v1.0.0                    ║");
        logger.info("║       Production-Grade Event Processing Pipeline        ║");
        logger.info("╚══════════════════════════════════════════════════════════╝");
        logger.info("");

        try {

            logger.info("▸ Phase 1: Loading configuration...");
            AppConfig config = new AppConfig();
            HttpClientUtil httpClient = new HttpClientUtil(config);

            logger.info("▸ Phase 2: Polling external API...");
            ApiPollingService pollingService = new ApiPollingService(config, httpClient);
            List<PollResponse> rawResponses = pollingService.pollAll();

            if (rawResponses.isEmpty()) {
                logger.error("No data received from any poll — aborting");
                System.exit(1);
            }

            logger.info("▸ Phase 3: Deduplicating events...");
            List<QuizEvent> allRawEvents = rawResponses.stream()
                    .flatMap(response -> response.getEvents().stream())
                    .collect(Collectors.toList());

            logger.info("  Total raw events across all polls: {}", allRawEvents.size());

            DeduplicationService deduplicationService = new DeduplicationService();
            List<QuizEvent> uniqueEvents = deduplicationService.deduplicate(allRawEvents);

            logger.info("  Unique events after deduplication: {}", uniqueEvents.size());
            logger.info("  Duplicates removed: {}", allRawEvents.size() - uniqueEvents.size());

            logger.info("▸ Phase 4: Aggregating scores...");
            AggregationEngine aggregationEngine = new AggregationEngine();
            aggregationEngine.aggregate(uniqueEvents);

            Map<String, Integer> scores = aggregationEngine.getScores();
            logger.info("  Participants: {}", scores.size());
            logger.info("  Combined score: {}", aggregationEngine.getTotalCombinedScore());

            logger.info("▸ Phase 5: Building leaderboard...");
            LeaderboardService leaderboardService = new LeaderboardService();
            List<LeaderboardEntry> leaderboard = leaderboardService.buildLeaderboard(scores);
            leaderboardService.printLeaderboard(leaderboard);

            logger.info("▸ Phase 6: Submitting leaderboard...");
            SubmissionService submissionService = new SubmissionService(config, httpClient);
            SubmissionResult result = submissionService.submit(leaderboard);

            long elapsed = System.currentTimeMillis() - startTime;
            logger.info("═══════════════════════════════════════════════════════════");
            logger.info("  Pipeline completed in {}.{}s", elapsed / 1000, elapsed % 1000);
            logger.info("  Submission Status: Received API Response");
            logger.info("═══════════════════════════════════════════════════════════");

        } catch (Exception e) {
            logger.error("Fatal error in pipeline: {}", e.getMessage(), e);
            System.exit(1);
        }
    }
}
