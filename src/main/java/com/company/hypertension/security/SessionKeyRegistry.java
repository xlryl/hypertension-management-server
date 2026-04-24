package com.company.hypertension.security;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionKeyRegistry {

    private final Map<String, String> sessionKeys = new ConcurrentHashMap<>();

    public void bind(String token, String sessionKey) {
        if (token == null || token.isBlank() || sessionKey == null || sessionKey.isBlank()) {
            return;
        }
        sessionKeys.put(token, sessionKey);
    }

    public String get(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        return sessionKeys.get(token);
    }

    public void remove(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        sessionKeys.remove(token);
    }
}
