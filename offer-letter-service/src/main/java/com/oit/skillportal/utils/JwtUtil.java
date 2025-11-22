package com.oit.skillportal.utils;




import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import java.security.Key;
import java.util.Date;
import java.util.List;
import java.util.Map;


public class JwtUtil {

    private static final String SECRET = "my-super-secret-key-my-super-secret-key"; // must be >= 32 chars
    private static final Key key = Keys.hmacShaKeyFor(SECRET.getBytes());

    // Generate token with username, role, and child roles
    public static String generateToken(String username, String role) {
        long expirationTime = 1000 * 60 * 60; // 1 hour

        return Jwts.builder()
                .setSubject(username)
                .setIssuer("my-app")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
                .addClaims(Map.of(
                        "role", role
                ))
                .signWith(key)
                .compact();
    }

    // Extract username
    public static String extractUsername(String token) {
        return Jwts.parser()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    // Extract role
    public static String extractRole(String token) {
        return (String) Jwts.parser()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody()
                .get("role");
    }

    // Extract child roles
    @SuppressWarnings("unchecked")
    public static List<String> extractChildRoles(String token) {
        return (List<String>) Jwts.parser()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody()
                .get("childRoles");
    }
}


