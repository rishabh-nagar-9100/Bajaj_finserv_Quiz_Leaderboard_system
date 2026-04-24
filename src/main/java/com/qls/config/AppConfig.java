package com.qls.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {

    private static final Logger logger = LoggerFactory.getLogger(AppConfig.class);
    private static final String CONFIG_FILE = "application.properties";

    private final String baseUrl;
    private final String regNo;

    private final int pollCount;
    private final int pollDelaySeconds;

    private final int timeoutSeconds;
    private final int connectTimeoutSeconds;

    private final int retryMaxAttempts;
    private final long retryInitialDelayMs;
    private final double retryBackoffMultiplier;

    private final int submissionMaxRetries;

    public AppConfig() {
        Properties props = loadProperties();

        this.baseUrl = resolveProperty(props, "api.base-url",
                "https://devapigw.vidalhealthtpa.com/srm-quiz-task");
        this.regNo = resolveRequiredProperty(props, "api.reg-no");

        this.pollCount = Integer.parseInt(
                resolveProperty(props, "api.poll-count", "10"));
        this.pollDelaySeconds = Integer.parseInt(
                resolveProperty(props, "api.poll-delay-seconds", "5"));

        this.timeoutSeconds = Integer.parseInt(
                resolveProperty(props, "api.timeout-seconds", "15"));
        this.connectTimeoutSeconds = Integer.parseInt(
                resolveProperty(props, "api.connect-timeout-seconds", "10"));

        this.retryMaxAttempts = Integer.parseInt(
                resolveProperty(props, "api.retry.max-attempts", "3"));
        this.retryInitialDelayMs = Long.parseLong(
                resolveProperty(props, "api.retry.initial-delay-ms", "1000"));
        this.retryBackoffMultiplier = Double.parseDouble(
                resolveProperty(props, "api.retry.backoff-multiplier", "2.0"));

        this.submissionMaxRetries = Integer.parseInt(
                resolveProperty(props, "submission.max-retries", "2"));

        logger.info("Configuration loaded — baseUrl={}, regNo={}, polls={}, delay={}s",
                baseUrl, regNo, pollCount, pollDelaySeconds);
    }

    private Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (is != null) {
                props.load(is);
                logger.debug("Loaded {} properties from {}", props.size(), CONFIG_FILE);
            } else {
                logger.warn("Config file {} not found on classpath — using defaults + env vars", CONFIG_FILE);
            }
        } catch (IOException e) {
            logger.error("Failed to load config file: {}", e.getMessage());
        }
        return props;
    }

    private String resolveProperty(Properties props, String key, String defaultValue) {
        String envKey = key.toUpperCase().replace('.', '_').replace('-', '_');
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isBlank()) {
            logger.debug("Config '{}' resolved from env var '{}'", key, envKey);
            return envValue;
        }
        return props.getProperty(key, defaultValue);
    }

    private String resolveRequiredProperty(Properties props, String key) {
        String value = resolveProperty(props, key, null);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required configuration '" + key + "' is missing. " +
                    "Set it in application.properties or as env var " +
                    key.toUpperCase().replace('.', '_').replace('-', '_'));
        }
        return value;
    }

    public String getBaseUrl()               { return baseUrl; }
    public String getRegNo()                 { return regNo; }
    public int    getPollCount()             { return pollCount; }
    public int    getPollDelaySeconds()      { return pollDelaySeconds; }
    public int    getTimeoutSeconds()        { return timeoutSeconds; }
    public int    getConnectTimeoutSeconds() { return connectTimeoutSeconds; }
    public int    getRetryMaxAttempts()       { return retryMaxAttempts; }
    public long   getRetryInitialDelayMs()   { return retryInitialDelayMs; }
    public double getRetryBackoffMultiplier(){ return retryBackoffMultiplier; }
    public int    getSubmissionMaxRetries()   { return submissionMaxRetries; }

    public String buildPollUrl(int pollIndex) {
        return String.format("%s/quiz/messages?regNo=%s&poll=%d", baseUrl, regNo, pollIndex);
    }

    public String buildSubmitUrl() {
        return baseUrl + "/quiz/submit";
    }

    @Override
    public String toString() {
        return "AppConfig{" +
                "baseUrl='" + baseUrl + '\'' +
                ", regNo='" + regNo + '\'' +
                ", pollCount=" + pollCount +
                ", pollDelaySeconds=" + pollDelaySeconds +
                ", retryMaxAttempts=" + retryMaxAttempts +
                '}';
    }
}
