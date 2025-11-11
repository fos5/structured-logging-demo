package dev.festus.structuredlogging.api;

public record PostRequest(
        String postId,
        String requestedBy
) {
}
