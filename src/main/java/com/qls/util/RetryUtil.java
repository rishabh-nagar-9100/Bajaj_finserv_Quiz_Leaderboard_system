package com.qls.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

public final class RetryUtil {

    private static final Logger logger = LoggerFactory.getLogger(RetryUtil.class);

    private RetryUtil() {

    }

    public static <T> T executeWithRetry(
            Supplier<T> operation,
            String operationName,
            int maxAttempts,
            long initialDelayMs,
            double backoffMultiplier) {

        long currentDelay = initialDelayMs;
        Exception lastException = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                T result = operation.get();
                if (attempt > 1) {
                    logger.info("✓ {} succeeded on attempt {}/{}", operationName, attempt, maxAttempts);
                }
                return result;
            } catch (Exception e) {
                lastException = e;

                if (!isRetryable(e)) {
                    logger.error("✗ {} failed with non-retryable error: {}", operationName, e.getMessage());
                    throw new RuntimeException("Non-retryable failure in " + operationName, e);
                }

                if (attempt < maxAttempts) {
                    logger.warn("⟳ {} failed (attempt {}/{}): {} — retrying in {}ms",
                            operationName, attempt, maxAttempts, e.getMessage(), currentDelay);
                    sleep(currentDelay);
                    currentDelay = (long) (currentDelay * backoffMultiplier);
                } else {
                    logger.error("✗ {} exhausted all {} attempts. Last error: {}",
                            operationName, maxAttempts, e.getMessage());
                }
            }
        }

        throw new RuntimeException(
                "All " + maxAttempts + " attempts exhausted for " + operationName, lastException);
    }

    private static boolean isRetryable(Exception e) {
        if (e instanceof java.net.http.HttpTimeoutException) return true;
        if (e instanceof java.net.ConnectException) return true;
        if (e instanceof java.io.IOException) return true;

        String msg = e.getMessage();
        if (msg != null) {
            if (msg.contains("status 5")) return true;
            if (msg.contains("status 429")) return true;
            if (msg.contains("status 4")) return false;
        }

        return true;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Retry sleep interrupted", ie);
        }
    }
}
