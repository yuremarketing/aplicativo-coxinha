package com.coxinha.app.model;

import java.util.Locale;

public enum UserRole {
    ADMIN,
    PDV,
    COZINHA,
    CUSTOMER;

    public static UserRole fromStringOrDefault(String value, UserRole fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return UserRole.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
