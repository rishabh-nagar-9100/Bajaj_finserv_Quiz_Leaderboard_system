package com.qls.service;

import com.qls.model.LeaderboardEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class LeaderboardService {

    private static final Logger logger = LoggerFactory.getLogger(LeaderboardService.class);

    public List<LeaderboardEntry> buildLeaderboard(Map<String, Integer> scores) {
        if (scores == null || scores.isEmpty()) {
            logger.warn("Cannot build leaderboard — no scores provided");
            return Collections.emptyList();
        }

        List<LeaderboardEntry> leaderboard = scores.entrySet().stream()
                .map(entry -> new LeaderboardEntry(entry.getKey(), entry.getValue()))
                .sorted()
                .collect(Collectors.toList());

        logger.info("Leaderboard built with {} participants", leaderboard.size());
        return leaderboard;
    }

    public int computeTotalScore(List<LeaderboardEntry> leaderboard) {
        return leaderboard.stream()
                .mapToInt(LeaderboardEntry::getTotalScore)
                .sum();
    }

    public void printLeaderboard(List<LeaderboardEntry> leaderboard) {
        int totalScore = computeTotalScore(leaderboard);

        logger.info("");
        logger.info("╔══════════════════════════════════════════════════╗");
        logger.info("║              FINAL LEADERBOARD                  ║");
        logger.info("╠══════╦═══════════════════════╦══════════════════╣");
        logger.info("║ Rank ║ Participant           ║ Total Score      ║");
        logger.info("╠══════╬═══════════════════════╬══════════════════╣");

        for (int i = 0; i < leaderboard.size(); i++) {
            LeaderboardEntry entry = leaderboard.get(i);
            logger.info("║ {}{} ║ {}{} ║ {}{} ║",
                    String.format("%4d", i + 1), "",
                    String.format("%-21s", entry.getParticipant()), "",
                    String.format("%16d", entry.getTotalScore()), "");
        }

        logger.info("╠══════╩═══════════════════════╬══════════════════╣");
        logger.info("║         TOTAL COMBINED SCORE  ║ {}{} ║",
                String.format("%16d", totalScore), "");
        logger.info("╚═══════════════════════════════╩══════════════════╝");
        logger.info("");
    }
}
