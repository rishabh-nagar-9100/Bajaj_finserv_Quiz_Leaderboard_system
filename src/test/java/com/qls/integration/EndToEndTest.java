package com.qls.integration;

import com.qls.model.LeaderboardEntry;
import com.qls.model.QuizEvent;
import com.qls.service.AggregationEngine;
import com.qls.service.DeduplicationService;
import com.qls.service.LeaderboardService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("End-to-End Pipeline Test")
class EndToEndTest {

    @Test
    @DisplayName("Full pipeline with simulated poll data and duplicates")
    void fullPipelineWithDuplicates() {

        List<QuizEvent> poll1 = Arrays.asList(
                new QuizEvent("R1", "Alice", 10),
                new QuizEvent("R1", "Bob", 20)
        );
        List<QuizEvent> poll2 = Arrays.asList(
                new QuizEvent("R1", "Alice", 10),
                new QuizEvent("R2", "Alice", 15),
                new QuizEvent("R2", "Bob", 25)
        );
        List<QuizEvent> poll3 = Arrays.asList(
                new QuizEvent("R1", "Bob", 20),
                new QuizEvent("R2", "Alice", 15),
                new QuizEvent("R3", "Charlie", 30)
        );

        List<QuizEvent> allEvents = new java.util.ArrayList<>();
        allEvents.addAll(poll1);
        allEvents.addAll(poll2);
        allEvents.addAll(poll3);
        assertEquals(8, allEvents.size());

        DeduplicationService dedup = new DeduplicationService();
        List<QuizEvent> unique = dedup.deduplicate(allEvents);
        assertEquals(5, unique.size());

        AggregationEngine agg = new AggregationEngine();
        agg.aggregate(unique);
        Map<String, Integer> scores = agg.getScores();

        assertEquals(25, scores.get("Alice"));
        assertEquals(45, scores.get("Bob"));
        assertEquals(30, scores.get("Charlie"));

        LeaderboardService lb = new LeaderboardService();
        List<LeaderboardEntry> board = lb.buildLeaderboard(scores);

        assertEquals("Bob", board.get(0).getParticipant());
        assertEquals(45, board.get(0).getTotalScore());
        assertEquals("Charlie", board.get(1).getParticipant());
        assertEquals("Alice", board.get(2).getParticipant());

        assertEquals(100, lb.computeTotalScore(board));
    }

    @Test
    @DisplayName("Pipeline with all duplicate data should not double-count")
    void pipelineAllDuplicates() {
        QuizEvent event = new QuizEvent("R1", "Alice", 10);
        List<QuizEvent> allEvents = Arrays.asList(
                event, event, event, event, event
        );

        DeduplicationService dedup = new DeduplicationService();
        List<QuizEvent> unique = dedup.deduplicate(allEvents);

        AggregationEngine agg = new AggregationEngine();
        agg.aggregate(unique);

        assertEquals(1, unique.size());
        assertEquals(10, agg.getTotalCombinedScore());
    }
}
