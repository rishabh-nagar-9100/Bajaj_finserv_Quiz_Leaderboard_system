package com.qls.service;

import com.qls.model.QuizEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Lock-free score aggregation engine.
 * Uses ConcurrentHashMap and AtomicInteger to prevent race conditions during score accumulation.
 */
public class AggregationEngine {

    private static final Logger logger = LoggerFactory.getLogger(AggregationEngine.class);

    private final ConcurrentHashMap<String, AtomicInteger> scoreMap = new ConcurrentHashMap<>();

    public void aggregate(List<QuizEvent> events) {
        if (events == null || events.isEmpty()) {
            logger.debug("Aggregation: empty input — nothing to aggregate");
            return;
        }

        for (QuizEvent event : events) {
            scoreMap.computeIfAbsent(event.getParticipant(), k -> new AtomicInteger(0))
                    .addAndGet(event.getScore());
        }

        logger.info("Aggregation: processed {} events → {} unique participants",
                events.size(), scoreMap.size());
    }

    public Map<String, Integer> getScores() {
        return scoreMap.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        e -> e.getValue().get()
                ));
    }

    public int getTotalCombinedScore() {
        return scoreMap.values().stream()
                .mapToInt(AtomicInteger::get)
                .sum();
    }

    public int getParticipantCount() {
        return scoreMap.size();
    }

    public void reset() {
        scoreMap.clear();
        logger.debug("Aggregation state reset");
    }
}
