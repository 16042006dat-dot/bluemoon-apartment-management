package com.bluemoon.backend.exception;

/** Chưa đăng nhập hoặc sai thông tin đăng nhập -> HTTP 401. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
