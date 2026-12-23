package com.example.ispitni_projekat_f.utils;

import com.example.ispitni_projekat_f.model.dto.UserDTO;
import com.example.ispitni_projekat_f.model.entity.UserStatus;
import com.example.ispitni_projekat_f.model.entity.UserType;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

public class JwtUtils {
    /** How long a login lasts. The login cookie uses the same value. */
    public static final Duration TOKEN_LIFETIME = Duration.ofDays(1);

    private static final String SECRET_VARIABLE = "JWT_SECRET";
    private static final int MIN_SECRET_BYTES = 32;
    private static final Key KEY = loadKey(System.getenv(SECRET_VARIABLE));

    static Key loadKey(String secret) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    SECRET_VARIABLE + " must be set to at least " + MIN_SECRET_BYTES + " characters, see README.md");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    public static String generateToken(UserDTO user) {
        return generateToken(user, Instant.now());
    }

    static String generateToken(UserDTO user, Instant issuedAt) {
        Date issued = Date.from(issuedAt);
        Date expires = Date.from(issuedAt.plus(TOKEN_LIFETIME));
        if (user.getUserType() == UserType.ANONYMOUS) {
            return Jwts.builder()
                    .setIssuedAt(issued)
                    .setExpiration(expires)
                    .claim("userId", user.getId())
                    .claim("userType", user.getUserType())
                    .claim("userStatus", user.getUserStatus())
                    .signWith(KEY, SignatureAlgorithm.HS256)
                    .compact();
        } else {
            return Jwts.builder()
                    .setIssuedAt(issued)
                    .setExpiration(expires)
                    .claim("userId", user.getId())
                    .claim("userType", user.getUserType())
                    .claim("userStatus", user.getUserStatus())
                    .claim("userName", user.getFirstName() + " " + user.getLastName())
                    .signWith(KEY, SignatureAlgorithm.HS256)
                    .compact();
        }
    }

    public static UserDTO parseToken(String token) throws JwtException {
        Jws<Claims> claimsJws = Jwts.parser()
                .setSigningKey(KEY)
                .build()
                .parseClaimsJws(token);

        Claims claims = claimsJws.getBody();
        // The parser rejects expired tokens, but accepts a token that has no expiry at all.
        if (claims.getExpiration() == null) {
            throw new UnsupportedJwtException("Token has no expiry");
        }

        Long userId = claims.get("userId", Long.class);
        String userType = claims.get("userType", String.class);
        String userStatus = claims.get("userStatus", String.class);
        String userName = (String) claims.getOrDefault("userName", " ");
        String[] names = userName.split(" ", 2);

        return new UserDTO(userId, "", "", names[0], names[1], UserType.valueOf(userType), UserStatus.valueOf(userStatus), 0L);
    }
}
