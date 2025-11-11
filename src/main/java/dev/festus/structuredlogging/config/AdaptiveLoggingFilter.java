package dev.festus.structuredlogging.config;

import ch.qos.logback.classic.spi.ILoggingEvent;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.json.JsonWriter;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;

@Component
public class AdaptiveLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AdaptiveLoggingFilter.class);

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    private static final int MAX_PAYLOAD_LENGTH = 200;
    private static final int MAX_HEADER_LENGTH = 200;

    private static final Set<String> SENSITIVE_HEADERS = Set.of(
            "authorization", "cookie", "set-cookie", "proxy-authorization"
    );

    private static final Set<String> LOGGABLE_CONTENT_TYPES = Set.of(
            "application/json",
            "application/xml",
            "text/plain",
            "text/html",
            "application/x-www-form-urlencoded"
    );
    public static final JsonWriter<ILoggingEvent> STRUCTURED_WRITER = JsonWriter.<ILoggingEvent>of((members) -> {
        members.add("time", event -> event.getInstant().toString());
        members.add("level", event -> event.getLevel().toString());
        members.add("thread", ILoggingEvent::getThreadName);
        members.add("logger", ILoggingEvent::getLoggerName);
        members.add("message", ILoggingEvent::getFormattedMessage);

        // ✅ Correlation ID (auto from MDC)
        members.add("correlationId", event -> MDC.get("correlationId"));

        members.add("application").usingMembers((application) -> {
            application.add("name", "MyService");
            application.add("version", "1.0.0");
        });

        members.add("node").usingMembers((node) -> {
            node.add("hostname", resolveHostname());
            node.add("ip", resolveIp());
        });
    }).withNewLineAtEnd();

    private static String resolveHostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown-host";
        }
    }

    private static String resolveIp() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "unknown-ip";
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String correlationId = UUID.randomUUID().toString();
        MDC.put("correlationId", correlationId);

        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        long startTime = System.currentTimeMillis();

        try {
            filterChain.doFilter(wrappedRequest, wrappedResponse);
        } catch (Exception ex) {
            long duration = System.currentTimeMillis() - startTime;
            logException(wrappedRequest, ex, duration);
            throw ex;
        } finally {
            long duration = System.currentTimeMillis() - startTime;

            if ("dev".equalsIgnoreCase(activeProfile)) {
                logRequest(wrappedRequest);
                logResponse(wrappedResponse, duration);
            } else { // prod or any other env
                logMetadataOnly(wrappedRequest, wrappedResponse, duration);
            }

            wrappedResponse.copyBodyToResponse();
            MDC.clear();
        }
    }

    private void logMetadataOnly(HttpServletRequest request, HttpServletResponse response, long duration) {
        log.info("Request: method={} uri={} status={} duration={}ms correlationId={}",
                request.getMethod(),
                request.getRequestURI(),
                response.getStatus(),
                duration,
                MDC.get("correlationId"));
    }

    private void logRequest(ContentCachingRequestWrapper request) {
        StringBuilder msg = new StringBuilder("Incoming Request: ")
                .append(request.getMethod()).append(" ")
                .append(request.getRequestURI());

        if (request.getQueryString() != null) {
            msg.append("?").append(request.getQueryString());
        }

        Collections.list(request.getHeaderNames())
                .forEach(headerName -> Collections.list(request.getHeaders(headerName))
                        .forEach(value ->
                                msg.append("\n  Header: ") // Truncate headers
                                        .append(headerName).append("=")
                                        .append(formatHeader(headerName, value))));

        if (isLoggableContentType(request.getContentType())) {
            byte[] buf = request.getContentAsByteArray();
            if (buf.length > 0) {
                String body = new String(buf, StandardCharsets.UTF_8);
                msg.append("\n  Body: ").append(truncate(body, MAX_PAYLOAD_LENGTH)); // Truncate body
            }
        }

        log.info(msg.toString());
    }

    private void logResponse(ContentCachingResponseWrapper response, long duration) {

        StringBuilder msg = new StringBuilder("Outgoing Response: ")
                .append("Status=").append(response.getStatus())
                .append(" (").append(duration).append(" ms)");

        response.getHeaderNames().forEach(headerName ->
                response.getHeaders(headerName).forEach(value ->
                        msg.append("\n  Header: ")
                                .append(headerName).append("=")
                                .append(formatHeader(headerName, value))));

        if (isLoggableContentType(response.getContentType())) {
            byte[] buf = response.getContentAsByteArray();
            if (buf.length > 0) {
                String body = new String(buf, StandardCharsets.UTF_8);
                msg.append("\n  Body: ").append(truncate(body, MAX_PAYLOAD_LENGTH)); // Truncate body
            }
        }

        log.info(msg.toString());
    }

    private void logException(ContentCachingRequestWrapper request, Exception ex, long duration) {
        StringBuilder msg = new StringBuilder("Request raised exception after ")
                .append(duration).append(" ms: ")
                .append(ex.getClass().getSimpleName()).append(" - ").append(ex.getMessage())
                .append("\nFailing Request: ").append(request.getMethod()).append(" ")
                .append(request.getRequestURI());

        if (request.getQueryString() != null) {
            msg.append("?").append(request.getQueryString());
        }

        Collections.list(request.getHeaderNames())
                .forEach(headerName -> Collections.list(request.getHeaders(headerName))
                        .forEach(value ->
                                msg.append("\n  Header: ") // Truncate headers
                                        .append(headerName).append("=")
                                        .append(formatHeader(headerName, value))));

        if (isLoggableContentType(request.getContentType())) {
            byte[] buf = request.getContentAsByteArray();
            if (buf.length > 0) {
                String body = new String(buf, StandardCharsets.UTF_8); // Truncate body
                msg.append("\n  Body: ").append(body);
            }
        }

        log.error(msg.toString(), ex);
    }

    private String formatHeader(String name, String value) {
        if (value == null) return null;
        if (SENSITIVE_HEADERS.contains(name.toLowerCase())) {
            return "***MASKED***";
        }
        return truncate(value, MAX_HEADER_LENGTH);
    }

    private String truncate(String value, int max) {
        if (value == null || value.length() <= max) return value;
        return value.substring(0, max) + "...(truncated)";
    }

    private boolean isLoggableContentType(String contentType) {
        if (contentType == null) return false;
        return LOGGABLE_CONTENT_TYPES.stream().anyMatch(contentType.toLowerCase()::startsWith);
    }
}
