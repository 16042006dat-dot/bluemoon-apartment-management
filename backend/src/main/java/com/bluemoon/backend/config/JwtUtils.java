package com.bluemoon.backend.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Tạo và giải mã JWT Token.
 *
 * Chuỗi bí mật KHÔNG viết cứng trong code: lấy từ jwt.secret = biến môi trường JWT_SECRET
 * (khai báo trong file .env, file này đã bị .gitignore chặn, không đẩy lên Git).
 */
@Component
public class JwtUtils {

    /** HS256 cần khóa tối thiểu 256 bit = 32 byte. */
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtUtils(@Value("${jwt.secret}") String secret,
                    @Value("${jwt.expiration-ms}") long expirationMs) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "Chưa cấu hình JWT_SECRET. Copy .env.example thành .env và điền JWT_SECRET.");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET quá ngắn: cần ít nhất " + MIN_SECRET_BYTES + " ký tự.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
    }

    /** Tạo Token chứa username (subject) và vai trò (claim "role"). */
    public String generateToken(String username, String role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(signingKey)
                .compact();
    }

    /** Lấy username từ Token (Token phải hợp lệ). */
    public String getUsername(String token) {
        return parseClaims(token).getSubject();
    }

    /** Token đúng chữ ký và chưa hết hạn. */
    public boolean isTokenValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
