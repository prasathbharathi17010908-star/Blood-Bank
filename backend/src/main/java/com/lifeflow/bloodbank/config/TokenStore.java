package com.lifeflow.bloodbank.config;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory session tokens (8 hours). Fine for a single-server academic project;
 * tokens are lost on restart. For production use Spring Security + JWT instead.
 */
@Component
public class TokenStore {
    private static final Duration TTL = Duration.ofHours(8);
    private static final SecureRandom RNG = new SecureRandom();
    private final Map<String, Instant> tokens = new ConcurrentHashMap<>();

    public String issue() {
        purge();
        byte[] bytes = new byte[32];
        RNG.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.put(token, Instant.now().plus(TTL));
        return token;
    }

    public boolean valid(String token) {
        Instant expiry = tokens.get(token);
        if (expiry == null) return false;
        if (expiry.isBefore(Instant.now())) {
            tokens.remove(token);
            return false;
        }
        return true;
    }

    public void revoke(String token) {
        tokens.remove(token);
    }

    private void purge() {
        Instant now = Instant.now();
        tokens.values().removeIf(e -> e.isBefore(now));
    }
}
