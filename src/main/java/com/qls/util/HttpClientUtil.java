package com.qls.util;

import com.qls.config.AppConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class HttpClientUtil {

    private static final Logger logger = LoggerFactory.getLogger(HttpClientUtil.class);

    private final HttpClient httpClient;
    private final Duration requestTimeout;

    public HttpClientUtil(AppConfig config) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(config.getConnectTimeoutSeconds()))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.requestTimeout = Duration.ofSeconds(config.getTimeoutSeconds());

        logger.debug("HttpClient initialized — connectTimeout={}s, requestTimeout={}s",
                config.getConnectTimeoutSeconds(), config.getTimeoutSeconds());
    }

    public String get(String url) {
        logger.debug("GET {}", url);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(requestTimeout)
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            validateResponse(response, url);

            logger.debug("GET {} → {} ({} bytes)", url, response.statusCode(), response.body().length());
            return response.body();

        } catch (java.net.http.HttpTimeoutException e) {
            throw new RuntimeException("HTTP GET timeout for " + url, e);
        } catch (Exception e) {
            throw new RuntimeException("HTTP GET failed for " + url + ": " + e.getMessage(), e);
        }
    }

    public String post(String url, String jsonBody) {
        logger.debug("POST {} — body: {}", url, jsonBody);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(requestTimeout)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            validateResponse(response, url);

            logger.debug("POST {} → {} ({} bytes)", url, response.statusCode(), response.body().length());
            return response.body();

        } catch (java.net.http.HttpTimeoutException e) {
            throw new RuntimeException("HTTP POST timeout for " + url, e);
        } catch (Exception e) {
            throw new RuntimeException("HTTP POST failed for " + url + ": " + e.getMessage(), e);
        }
    }

    private void validateResponse(HttpResponse<String> response, String url) {
        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            String msg = String.format("HTTP status %d for %s — body: %s",
                    status, url, truncate(response.body(), 200));
            logger.error(msg);
            throw new RuntimeException(msg);
        }
    }

    private String truncate(String s, int maxLength) {
        if (s == null) return "null";
        return s.length() <= maxLength ? s : s.substring(0, maxLength) + "...";
    }
}
