package com.library.member_service.security;

import com.library.member_service.domain.User;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Issues the access token (FR-MEM-03). The contract with the other services:
 *  - HS256, signed with the shared Base64 secret (security.jwt.secret);
 *  - sub = user id;  roles = ["MEMBER" | "LIBRARIAN" | "ADMIN"] (no ROLE_ prefix);
 *  - memberId = user id (Fines Service compares it with the id in the URL);
 *  - exp is always present (the Gateway rejects tokens without it).
 */
@Component
public class JwtService {

    private final byte[] secret;
    private final long expirationMinutes;

    public JwtService(@Value("${security.jwt.secret}") String base64Secret,
                      @Value("${security.jwt.expiration-minutes:60}") long expirationMinutes) {
        this.secret = Base64.getDecoder().decode(base64Secret);
        if (secret.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must decode to at least 32 bytes");
        }
        this.expirationMinutes = expirationMinutes;
    }

    public String generate(User user) {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(String.valueOf(user.getId()))
                .issuer("member-service")
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(expirationMinutes * 60)))
                .claim("roles", List.of(user.getRole().name()))
                .claim("memberId", user.getId())
                .claim("name", user.getName())
                .claim("email", user.getEmail())
                .build();
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(new MACSigner(secret));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Could not sign the access token", e);
        }
    }

    public long expiresInSeconds() {
        return expirationMinutes * 60;
    }
}
