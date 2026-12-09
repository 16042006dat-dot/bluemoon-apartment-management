package com.bluemoon.backend.dto;

/** Body của POST /api/auth/login. */
public record LoginRequest(String username, String password) {}
