package com.storex.common.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.AppenderBase;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DiscordAppender extends AppenderBase<ILoggingEvent> {

    private String webhookUrl;
    private HttpClient httpClient;
    private ExecutorService asyncExecutor;

    @Override
    public void start() {
        if (webhookUrl == null || webhookUrl.isBlank()) {
            addError("Discord webhookUrl is not configured for appender [" + name + "].");
            return;
        }
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.asyncExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "discord-log-notifier");
            t.setDaemon(true);
            return t;
        });
        super.start();
    }

    @Override
    public void stop() {
        if (asyncExecutor != null) {
            asyncExecutor.shutdownNow();
        }
        super.stop();
    }

    @Override
    protected void append(ILoggingEvent eventObject) {
        if (!isStarted() || eventObject == null) {
            return;
        }
        if (eventObject.getLevel().levelInt != Level.ERROR_INT) {
            return;
        }

        String formattedMessage = eventObject.getFormattedMessage();
        String loggerName = eventObject.getLoggerName();
        String threadName = eventObject.getThreadName();
        String requestId = eventObject.getMDCPropertyMap().get("requestId");
        String timestamp = Instant.ofEpochMilli(eventObject.getTimeStamp()).toString();

        StringBuilder description = new StringBuilder();
        description.append("**Logger:** `").append(loggerName).append("`\n");
        description.append("**Thread:** `").append(threadName).append("`\n");
        if (requestId != null && !requestId.isBlank()) {
            description.append("**RequestId:** `").append(requestId).append("`\n");
        }
        description.append("**Message:** ").append(formattedMessage);

        IThrowableProxy throwableProxy = eventObject.getThrowableProxy();
        if (throwableProxy != null) {
            String stacktrace = ThrowableProxyUtil.asString(throwableProxy);
            String trimmedStack = stacktrace.length() > 1000
                    ? stacktrace.substring(0, 1000) + "...(truncated)"
                    : stacktrace;
            description.append("\n```text\n").append(trimmedStack).append("\n```");
        }

 
        String jsonPayload = buildDiscordEmbedJson(
                "🚨 ERROR Alert - StoreX",
                description.toString(),
                15158332,
                timestamp
        );

        asyncExecutor.submit(() -> sendWebhook(jsonPayload));
    }

    private void sendWebhook(String jsonPayload) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                addWarn("Discord webhook returned HTTP " + response.statusCode() + ": " + response.body());
            }
        } catch (Exception ex) {
            addWarn("Failed to send error alert to Discord: " + ex.getMessage());
        }
    }

    private String buildDiscordEmbedJson(String title, String description, int colorDecimal, String timestamp) {
        return "{"
                + "\"embeds\": [{"
                + "\"title\": \"" + escapeJson(title) + "\","
                + "\"description\": \"" + escapeJson(description) + "\","
                + "\"color\": " + colorDecimal + ","
                + "\"timestamp\": \"" + escapeJson(timestamp) + "\""
                + "}]"
                + "}";
    }

    private String escapeJson(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    public String getWebhookUrl() {
        return webhookUrl;
    }

    public void setWebhookUrl(String webhookUrl) {
        this.webhookUrl = webhookUrl;
    }
}
