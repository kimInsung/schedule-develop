package com.example.scheduledevelop.common.config;

import at.favre.lib.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Component;

/**
 * Provides BCrypt password hashing and verification without introducing Spring Security.
 */
@Component
public class PasswordEncoder {

    /**
     * Encodes a raw password into a salted BCrypt hash string.
     */
    public String encode(String rawPassword) {
        return BCrypt.withDefaults().hashToString(BCrypt.MIN_COST, rawPassword.toCharArray());
    }

    /**
     * Verifies a raw password against an encoded BCrypt hash in constant time.
     */
    public boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        BCrypt.Result result = BCrypt.verifyer().verify(rawPassword.toCharArray(), encodedPassword);
        return result.verified;
    }
}
