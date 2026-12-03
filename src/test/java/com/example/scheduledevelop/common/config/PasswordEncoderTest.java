package com.example.scheduledevelop.common.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for BCrypt PasswordEncoder hashing and verification behavior.
 */
class PasswordEncoderTest {

    private final PasswordEncoder passwordEncoder = new PasswordEncoder();

    @Test
    void encodeProducesSaltedBcryptHashAndMatchesOriginalPassword() {
        String raw = "password1234";
        String encoded1 = passwordEncoder.encode(raw);
        String encoded2 = passwordEncoder.encode(raw);

        assertNotEquals(raw, encoded1);
        assertNotEquals(encoded1, encoded2);
        assertTrue(encoded1.startsWith("$2a$"));
        assertTrue(passwordEncoder.matches(raw, encoded1));
        assertTrue(passwordEncoder.matches(raw, encoded2));
        assertFalse(passwordEncoder.matches("wrongPassword", encoded1));
    }

    @Test
    void matchesReturnsFalseWhenInputsAreNull() {
        String encoded = passwordEncoder.encode("password1234");

        assertFalse(passwordEncoder.matches(null, encoded));
        assertFalse(passwordEncoder.matches("password1234", null));
        assertFalse(passwordEncoder.matches(null, null));
    }
}
