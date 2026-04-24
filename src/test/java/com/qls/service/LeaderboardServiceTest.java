package com.qls.service;

import com.qls.model.LeaderboardEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("LeaderboardService Tests")
class LeaderboardServiceTest {

    private LeaderboardService leaderboardService;

    @BeforeEach
    void setUp() {
        leaderboardService = new LeaderboardService();
    }

    @Nested
    @DisplayName("Leaderboard Sorting")
    class Sorting {

        @Test
        @DisplayName("Should sort by totalScore descending")
        void shouldSortByScoreDescending() {
            Map<String, Integer> scores = new HashMap<>();
            scores.put("Alice", 50);
            scores.put("Bob", 100);
            scores.put("Charlie", 75);

            List<LeaderboardEntry> leaderboard = leaderboardService.buildLeaderboard(scores);

            assertEquals(3, leaderboard.size());
            assertEquals("Bob", leaderboard.get(0).getParticipant());
            assertEquals(100, leaderboard.get(0).getTotalScore());
            assertEquals("Charlie", leaderboard.get(1).getParticipant());
            assertEquals(75, leaderboard.get(1).getTotalScore());
            assertEquals("Alice", leaderboard.get(2).getParticipant());
            assertEquals(50, leaderboard.get(2).getTotalScore());
        }

        @Test
        @DisplayName("Should break ties alphabetically by participant name")
        void shouldBreakTiesAlphabetically() {
            Map<String, Integer> scores = new HashMap<>();
            scores.put("Charlie", 100);
            scores.put("Alice", 100);
            scores.put("Bob", 100);

            List<LeaderboardEntry> leaderboard = leaderboardService.buildLeaderboard(scores);

            assertEquals(3, leaderboard.size());
            assertEquals("Alice", leaderboard.get(0).getParticipant());
            assertEquals("Bob", leaderboard.get(1).getParticipant());
            assertEquals("Charlie", leaderboard.get(2).getParticipant());
        }

        @Test
        @DisplayName("Should handle mixed scores with some ties")
        void shouldHandleMixedScoresWithTies() {
            Map<String, Integer> scores = new HashMap<>();
            scores.put("Dave", 50);
            scores.put("Alice", 100);
            scores.put("Charlie", 50);
            scores.put("Bob", 100);

            List<LeaderboardEntry> leaderboard = leaderboardService.buildLeaderboard(scores);

            assertEquals("Alice", leaderboard.get(0).getParticipant());
            assertEquals("Bob", leaderboard.get(1).getParticipant());

            assertEquals("Charlie", leaderboard.get(2).getParticipant());
            assertEquals("Dave", leaderboard.get(3).getParticipant());
        }
    }

    @Nested
    @DisplayName("Total Score Computation")
    class TotalScore {

        @Test
        @DisplayName("Should compute correct total combined score")
        void shouldComputeTotalScore() {
            Map<String, Integer> scores = new HashMap<>();
            scores.put("Alice", 100);
            scores.put("Bob", 120);
            scores.put("Charlie", 80);

            List<LeaderboardEntry> leaderboard = leaderboardService.buildLeaderboard(scores);
            int total = leaderboardService.computeTotalScore(leaderboard);

            assertEquals(300, total);
        }

        @Test
        @DisplayName("Should return 0 for empty leaderboard")
        void shouldReturnZeroForEmpty() {
            assertEquals(0, leaderboardService.computeTotalScore(Collections.emptyList()));
        }
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("Should handle empty scores map")
        void shouldHandleEmptyScores() {
            List<LeaderboardEntry> leaderboard = leaderboardService.buildLeaderboard(Collections.emptyMap());
            assertTrue(leaderboard.isEmpty());
        }

        @Test
        @DisplayName("Should handle null scores map")
        void shouldHandleNullScores() {
            List<LeaderboardEntry> leaderboard = leaderboardService.buildLeaderboard(null);
            assertTrue(leaderboard.isEmpty());
        }

        @Test
        @DisplayName("Should handle single participant")
        void shouldHandleSingleParticipant() {
            Map<String, Integer> scores = Collections.singletonMap("Alice", 42);

            List<LeaderboardEntry> leaderboard = leaderboardService.buildLeaderboard(scores);

            assertEquals(1, leaderboard.size());
            assertEquals("Alice", leaderboard.get(0).getParticipant());
            assertEquals(42, leaderboard.get(0).getTotalScore());
        }
    }
}
