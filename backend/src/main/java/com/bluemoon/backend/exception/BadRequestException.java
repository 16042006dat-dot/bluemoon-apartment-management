package com.bluemoon.backend.exception;

/** Dữ liệu gửi lên không hợp lệ -> HTTP 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
