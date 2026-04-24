package com.qls.service;

import com.qls.model.QuizEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DeduplicationService Tests")
class DeduplicationServiceTest {

    private DeduplicationService deduplicationService;

    @BeforeEach
    void setUp() {
        deduplicationService = new DeduplicationService();
    }

    @Nested
    @DisplayName("Basic Deduplication")
    class BasicDeduplication {

        @Test
        @DisplayName("Should remove duplicate events based on roundId + participant")
        void shouldRemoveDuplicates() {
            List<QuizEvent> events = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R1", "Bob", 20),
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R2", "Alice", 15)
            );

            List<QuizEvent> result = deduplicationService.deduplicate(events);

            assertEquals(3, result.size());
            assertEquals("Alice", result.get(0).getParticipant());
            assertEquals("R1", result.get(0).getRoundId());
            assertEquals("Bob", result.get(1).getParticipant());
            assertEquals("Alice", result.get(2).getParticipant());
            assertEquals("R2", result.get(2).getRoundId());
        }

        @Test
        @DisplayName("Should keep first occurrence when duplicates have different scores")
        void shouldKeepFirstOccurrence() {

            List<QuizEvent> events = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R1", "Alice", 99)
            );

            List<QuizEvent> result = deduplicationService.deduplicate(events);

            assertEquals(1, result.size());
            assertEquals(10, result.get(0).getScore());
        }
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("Should handle empty input")
        void shouldHandleEmptyInput() {
            List<QuizEvent> result = deduplicationService.deduplicate(Collections.emptyList());
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Should handle null input")
        void shouldHandleNullInput() {
            List<QuizEvent> result = deduplicationService.deduplicate(null);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Should handle all duplicates — returns only first batch")
        void shouldHandleAllDuplicates() {
            QuizEvent event = new QuizEvent("R1", "Alice", 10);
            List<QuizEvent> events = Arrays.asList(event, event, event, event, event);

            List<QuizEvent> result = deduplicationService.deduplicate(events);

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("Should handle no duplicates — all unique")
        void shouldHandleNoDuplicates() {
            List<QuizEvent> events = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R2", "Bob", 20),
                    new QuizEvent("R3", "Charlie", 30)
            );

            List<QuizEvent> result = deduplicationService.deduplicate(events);

            assertEquals(3, result.size());
        }

        @Test
        @DisplayName("Should handle single event")
        void shouldHandleSingleEvent() {
            List<QuizEvent> events = Collections.singletonList(
                    new QuizEvent("R1", "Alice", 10)
            );

            List<QuizEvent> result = deduplicationService.deduplicate(events);

            assertEquals(1, result.size());
        }
    }

    @Nested
    @DisplayName("Stateful Cross-Batch Deduplication")
    class StatefulDeduplication {

        @Test
        @DisplayName("Should deduplicate across multiple calls (simulates multiple polls)")
        void shouldDeduplicateAcrossBatches() {
            List<QuizEvent> batch1 = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R1", "Bob", 20)
            );

            List<QuizEvent> batch2 = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R2", "Alice", 15)
            );

            List<QuizEvent> result1 = deduplicationService.deduplicate(batch1);
            List<QuizEvent> result2 = deduplicationService.deduplicate(batch2);

            assertEquals(2, result1.size());
            assertEquals(1, result2.size());
            assertEquals("R2", result2.get(0).getRoundId());
        }

        @Test
        @DisplayName("Should track unique key count correctly")
        void shouldTrackKeyCount() {
            List<QuizEvent> events = Arrays.asList(
                    new QuizEvent("R1", "Alice", 10),
                    new QuizEvent("R1", "Bob", 20),
                    new QuizEvent("R1", "Alice", 10)
            );

            deduplicationService.deduplicate(events);

            assertEquals(2, deduplicationService.getUniqueKeyCount());
            assertTrue(deduplicationService.hasKey("R1|Alice"));
            assertTrue(deduplicationService.hasKey("R1|Bob"));
            assertFalse(deduplicationService.hasKey("R2|Alice"));
        }

        @Test
        @DisplayName("Should reset state correctly")
        void shouldResetState() {
            deduplicationService.deduplicate(
                    Collections.singletonList(new QuizEvent("R1", "Alice", 10)));

            assertEquals(1, deduplicationService.getUniqueKeyCount());

            deduplicationService.reset();

            assertEquals(0, deduplicationService.getUniqueKeyCount());

            List<QuizEvent> result = deduplicationService.deduplicate(
                    Collections.singletonList(new QuizEvent("R1", "Alice", 10)));
            assertEquals(1, result.size());
        }
    }

    @Nested
    @DisplayName("Thread Safety")
    class ThreadSafety {

        @Test
        @DisplayName("Should be safe under concurrent access")
        void shouldBeThreadSafe() throws InterruptedException {
            int threadCount = 10;
            int eventsPerThread = 100;
            CountDownLatch latch = new CountDownLatch(threadCount);
            AtomicInteger totalUnique = new AtomicInteger(0);

            ExecutorService executor = Executors.newFixedThreadPool(threadCount);

            for (int t = 0; t < threadCount; t++) {
                executor.submit(() -> {
                    try {
                        for (int i = 0; i < eventsPerThread; i++) {
                            List<QuizEvent> events = Collections.singletonList(
                                    new QuizEvent("R" + i, "Participant", 1));
                            List<QuizEvent> result = deduplicationService.deduplicate(events);
                            totalUnique.addAndGet(result.size());
                        }
                    } finally {
                        latch.countDown();
                    }
                });
            }

            latch.await();
            executor.shutdown();

            assertEquals(eventsPerThread, deduplicationService.getUniqueKeyCount());
            assertEquals(eventsPerThread, totalUnique.get());
        }
    }
}
