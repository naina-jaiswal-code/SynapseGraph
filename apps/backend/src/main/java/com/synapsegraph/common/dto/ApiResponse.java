package com.synapsegraph.common.dto;

import java.time.Instant;
import java.time.format.DateTimeFormatter;

public record ApiResponse<T>(boolean success, T data, String timestamp) {

    private static String now() {
        return DateTimeFormatter.ISO_INSTANT.format(Instant.now());
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, now());
    }

    public static <T> ApiResponse<T> error(T data) {
        return new ApiResponse<>(false, data, now());
    }
}
