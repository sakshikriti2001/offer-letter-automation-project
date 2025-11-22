package com.oit.skillportal.utils;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;


@Slf4j
@Component
public class PasswordResetTokenUtil {

    private static final long EXPIRATION_TIME = 15 * 60 * 1000; // 15 minutes
    // 256-bit secret key
    private static final SecretKey SECRET_KEY = Keys.secretKeyFor(SignatureAlgorithm.HS256);


    /**
     * Generate a password reset token for given user email.
     */

    public static String generateResetToken(String email) {
        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(SECRET_KEY)
                .compact();
    }

    /**
     * Validate the token and return email if valid.
     */

    public static Claims validateToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(SECRET_KEY)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            throw new JwtException("Expired token", e);
        } catch (JwtException e) {
            throw new JwtException("Invalid token", e);
        }
    }

    /**
     * Extract email from token
     */
    public static String extractEmail(String token) {
        return validateToken(token).getSubject();
    }

}
