package com.qls.service;

import com.qls.model.QuizEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("AggregationEngine Tests")
class AggregationEngineTest {

    private AggregationEngine engine;

    @BeforeEach
    void setUp() {
        engine = new AggregationEngine();
    }

    @Nested
    @DisplayName("Basic Aggregation")
    class BasicAggregation {

        @Test
        @DisplayName("Should aggregate scores for multiple participants")
        void shouldAggregateMultipleParticipants() {
            List<QuizEvent> events = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R1", "Bob", 20),
                    new QuizEvent("R2", "Alice", 15),
                    new QuizEvent("R2", "Bob", 25)
            );

            engine.aggregate(events);
            Map<String, Integer> scores = engine.getScores();

            assertEquals(2, scores.size());
            assertEquals(25, scores.get("Alice"));
            assertEquals(45, scores.get("Bob"));
        }

        @Test
        @DisplayName("Should handle single participant")
        void shouldHandleSingleParticipant() {
            List<QuizEvent> events = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R2", "Alice", 20),
                    new QuizEvent("R3", "Alice", 30)
            );

            engine.aggregate(events);
            Map<String, Integer> scores = engine.getScores();

            assertEquals(1, scores.size());
            assertEquals(60, scores.get("Alice"));
        }

        @Test
        @DisplayName("Should compute correct total combined score")
        void shouldComputeTotalCombinedScore() {
            List<QuizEvent> events = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R1", "Bob", 20),
                    new QuizEvent("R2", "Charlie", 30)
            );

            engine.aggregate(events);

            assertEquals(60, engine.getTotalCombinedScore());
        }
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("Should handle empty input")
        void shouldHandleEmptyInput() {
            engine.aggregate(Collections.emptyList());

            assertTrue(engine.getScores().isEmpty());
            assertEquals(0, engine.getTotalCombinedScore());
        }

        @Test
        @DisplayName("Should handle null input")
        void shouldHandleNullInput() {
            engine.aggregate(null);

            assertTrue(engine.getScores().isEmpty());
        }

        @Test
        @DisplayName("Should handle zero scores")
        void shouldHandleZeroScores() {
            List<QuizEvent> events = Arrays.asList(
                    new QuizEvent("R1", "Alice", 0),
                    new QuizEvent("R2", "Alice", 0)
            );

            engine.aggregate(events);

            assertEquals(0, engine.getScores().get("Alice"));
        }

        @Test
        @DisplayName("Should handle single event")
        void shouldHandleSingleEvent() {
            List<QuizEvent> events = Collections.singletonList(
                    new QuizEvent("R1", "Alice", 42)
            );

            engine.aggregate(events);

            assertEquals(42, engine.getScores().get("Alice"));
            assertEquals(1, engine.getParticipantCount());
        }
    }

    @Nested
    @DisplayName("Incremental Aggregation")
    class IncrementalAggregation {

        @Test
        @DisplayName("Should accumulate scores across multiple aggregate() calls")
        void shouldAccumulateAcrossCalls() {
            List<QuizEvent> batch1 = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R1", "Bob", 20)
            );

            List<QuizEvent> batch2 = Arrays.asList(
                    new QuizEvent("R2", "Alice", 15),
                    new QuizEvent("R2", "Charlie", 30)
            );

            engine.aggregate(batch1);
            engine.aggregate(batch2);

            Map<String, Integer> scores = engine.getScores();
            assertEquals(3, scores.size());
            assertEquals(25, scores.get("Alice"));
            assertEquals(20, scores.get("Bob"));
            assertEquals(30, scores.get("Charlie"));
            assertEquals(75, engine.getTotalCombinedScore());
        }

        @Test
        @DisplayName("Should reset state correctly")
        void shouldResetState() {
            engine.aggregate(Collections.singletonList(new QuizEvent("R1", "Alice", 100)));
            assertEquals(100, engine.getTotalCombinedScore());

            engine.reset();

            assertEquals(0, engine.getTotalCombinedScore());
            assertEquals(0, engine.getParticipantCount());
        }
    }
}
