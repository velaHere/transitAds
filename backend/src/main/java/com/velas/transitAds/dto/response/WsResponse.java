package com.velas.transitAds.dto.response;

import java.time.Instant;

public record WsResponse<T>(
        boolean success,
        String event,
        String message,
        T data,
        Instant timestamp
) {
    public static <T> WsResponse<T> success(String event, String message, T data) {
        return new WsResponse<>(true, event, message, data, Instant.now());
    }

    public static <T> WsResponse<T> success(String event, T data) {
        return success(event, null, data);
    }

    public static <T> WsResponse<T> failure(String event, String message) {
        return new WsResponse<>(false, event, message, null, Instant.now());
    }
}
