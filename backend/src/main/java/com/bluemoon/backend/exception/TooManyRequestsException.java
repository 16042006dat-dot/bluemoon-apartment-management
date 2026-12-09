package com.bluemoon.backend.exception;

/** Gửi yêu cầu quá nhanh / quá nhiều lần (vd: xin mã OTP liên tục) -> HTTP 429. */
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
