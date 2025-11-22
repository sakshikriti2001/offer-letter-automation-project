package com.oit.skillportal.utility;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public class JwtUtil {
    public static String decrypt(String token, String secretKey) {
        // Generate HMAC key
        SecretKey key = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));

        // Parse the token
        JwtParser parser = Jwts.parser()
                .verifyWith(key)
                .build();

        Claims claims = parser
                .parseSignedClaims(token)
                .getPayload();

        // Extract the "data" field
        Object data = claims.get("data");

        return data != null ? data.toString() : null;
    }

    public static String encrypt(Object data, String secretKey) {
        if (secretKey == null || secretKey.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("Secret key must be at least 32 bytes (256 bits) for HS256.");
        }

        SecretKey key = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
        Date now = new Date();

        return Jwts.builder()
                .setHeaderParam("typ", "JWT")
                .setIssuedAt(now)
                .claim("data", data) // stores actual object, not a string
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public static String decodeBase64(String encodedKey) {
        byte[] keyBytes = Decoders.BASE64.decode(encodedKey);
        return new String(keyBytes, StandardCharsets.UTF_8); // convert bytes to string
    }

    public static String encodeBase64(String key) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8); // convert string to bytes
        return Encoders.BASE64.encode(keyBytes);
    }
}
