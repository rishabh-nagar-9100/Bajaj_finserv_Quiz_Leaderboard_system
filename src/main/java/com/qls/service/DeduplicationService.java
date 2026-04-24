package com.qls.service;

import com.qls.model.QuizEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Provides O(1) deduplication using a ConcurrentHashMap-backed Set.
 * The composite key (roundId + participant) ensures identical events across overlapping polls are processed exactly once.
 */
public class DeduplicationService {

    private static final Logger logger = LoggerFactory.getLogger(DeduplicationService.class);

    private final Set<String> seenKeys = ConcurrentHashMap.newKeySet();

    public List<QuizEvent> deduplicate(List<QuizEvent> events) {
        if (events == null || events.isEmpty()) {
            logger.debug("Deduplication: empty input — nothing to process");
            return Collections.emptyList();
        }

        List<QuizEvent> uniqueEvents = new ArrayList<>();
        int duplicateCount = 0;

        for (QuizEvent event : events) {
            String key = event.deduplicationKey();

            if (seenKeys.add(key)) {
                uniqueEvents.add(event);
            } else {
                duplicateCount++;
                logger.trace("Duplicate detected and dropped: {}", key);
            }
        }

        logger.info("Deduplication: {} input → {} unique, {} duplicates dropped",
                events.size(), uniqueEvents.size(), duplicateCount);

        return uniqueEvents;
    }

    public int getUniqueKeyCount() {
        return seenKeys.size();
    }

    public boolean hasKey(String key) {
        return seenKeys.contains(key);
    }

    public void reset() {
        seenKeys.clear();
        logger.debug("Deduplication state reset");
    }
}
