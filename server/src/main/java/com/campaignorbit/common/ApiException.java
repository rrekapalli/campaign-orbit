package com.campaignorbit.common;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final String code;
    private final HttpStatus status;

    public ApiException(String code, HttpStatus status, String message) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public String code() {
        return code;
    }

    public HttpStatus status() {
        return status;
    }

    public static ApiException notFound() {
        return new ApiException("NOT_FOUND", HttpStatus.NOT_FOUND, "Not found.");
    }

    public static ApiException forbidden(String message) {
        return new ApiException("FORBIDDEN", HttpStatus.FORBIDDEN, message);
    }

    public static ApiException conflict(String message) {
        return new ApiException("CONFLICT", HttpStatus.CONFLICT, message);
    }

    public static ApiException validation(String message) {
        return new ApiException("VALIDATION", HttpStatus.BAD_REQUEST, message);
    }

    public static ApiException unauthenticated() {
        return new ApiException("UNAUTHENTICATED", HttpStatus.UNAUTHORIZED, "Sign in required.");
    }
}
