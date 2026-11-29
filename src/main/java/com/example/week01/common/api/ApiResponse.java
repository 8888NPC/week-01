package com.example.week01.common.api;

import java.util.Map;

public record ApiResponse<T>(String code, String message, T data, Map<String, String> errors) {
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>("OK", "请求成功", data, Map.of());
    }

    public static ApiResponse<Void> failure(ErrorCode code, String message, Map<String, String> errors) {
        return new ApiResponse<>(code.name(), message, null, Map.copyOf(errors));
    }
}
