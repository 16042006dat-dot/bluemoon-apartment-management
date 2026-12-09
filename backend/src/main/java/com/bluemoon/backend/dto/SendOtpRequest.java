package com.bluemoon.backend.dto;

/** Body của POST /api/auth/register/send-otp. */
public record SendOtpRequest(String email) {}
