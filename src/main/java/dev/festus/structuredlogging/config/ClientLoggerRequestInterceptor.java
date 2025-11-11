package dev.festus.structuredlogging.config;

import dev.festus.structuredlogging.jsonPlaceHolder.JsonPlaceHolderConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Slf4j
public class ClientLoggerRequestInterceptor implements ClientHttpRequestInterceptor {

    private static final int MAX_PAYLOAD_LENGTH = 10000;
    private static final int MAX_HEADER_LENGTH = 200;

    private static final Set<String> SENSITIVE_HEADERS = Set.of(
            "authorization", "cookie", "set-cookie", "proxy-authorization"
    );

    private static final Set<String> LOGGABLE_CONTENT_TYPES = Set.of(
            "application/json", "application/xml", "text/plain", "text/html"
    );

    public ClientLoggerRequestInterceptor(JsonPlaceHolderConfig config) {
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
        logRequest(request, body);
        long startTime = System.currentTimeMillis();
        ClientHttpResponse response = execution.execute(request, body);
        long duration = System.currentTimeMillis() - startTime;
        return logResponse(response, request, duration);
    }

    private void logRequest(HttpRequest request, byte[] body){
        StringBuilder msg = new StringBuilder("External Request: ")
                .append(request.getMethod()).append(" ").append(request.getURI());
        
        request.getHeaders().forEach((name, values) -> values.forEach(value ->
                msg.append("\n  Header: ").append(name).append("=").append(formatHeader(name, value)))
        );
        
        if (isLoggable(request.getHeaders().getContentType().toString()) && body != null && body.length > 0) {
            msg.append("\n  Body: ").append(truncate(new String(body, StandardCharsets.UTF_8)));
        }
        log.info(msg.toString());
    }

    private ClientHttpResponse logResponse(ClientHttpResponse response, HttpRequest request, long duration) throws IOException {
        StringBuilder msg = new StringBuilder("External Response for ")
                .append(request.getMethod()).append(" ").append(request.getURI())
                .append("\nStatus: ").append(response.getStatusCode())
                .append(" (").append(duration).append(" ms)");

        response.getHeaders().forEach((name, values) -> values.forEach(value ->
                msg.append("\n  Header: ").append(name).append("=").append(formatHeader(name, value)))
        );

        byte [] responseBody = response.getBody().readAllBytes();
        if (isLoggable(response.getHeaders().getContentType().toString()) && responseBody.length > 0) {
            msg.append("\n  Body: ").append(truncate(new String(responseBody, StandardCharsets.UTF_8)));
        }
        log.info(msg.toString());
        return new BufferingClientHttpWrapper(response,responseBody);
    }

    private String formatHeader(String name, String value) {
        if (value == null) return null;
        if (SENSITIVE_HEADERS.contains(name.toLowerCase())) {
            return "***MASKED***";
        }
        if (value.length() <= MAX_HEADER_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_HEADER_LENGTH) + "...(truncated)";
    }

    private String truncate(String content) {
        if (content == null || content.length() <= MAX_PAYLOAD_LENGTH) {
            return content;
        }
        return content.substring(0, MAX_PAYLOAD_LENGTH) + "...(truncated)";
    }

    private boolean isLoggable(String contentType) {
        if (contentType == null) return false;
        return LOGGABLE_CONTENT_TYPES.stream().anyMatch(contentType.toLowerCase()::startsWith);
    }
}
