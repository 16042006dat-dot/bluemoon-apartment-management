package com.bluemoon.backend.exception;

/** Xung đột dữ liệu (trùng mã, đã thanh toán...) -> HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
