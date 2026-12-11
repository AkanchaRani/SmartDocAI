package com.akancha.smartdocai.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Component
public class PasswordStorage {

    private static final String LONG_PASSWORD_PREFIX = "bcrypt-sha256:";
    private final PasswordEncoder bcrypt;

    public PasswordStorage(PasswordEncoder bcrypt) {
        this.bcrypt = bcrypt;
    }

    public String encode(String password) {
        byte[] bytes = password.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= 72) {
            return bcrypt.encode(password);
        }
        return LONG_PASSWORD_PREFIX + bcrypt.encode(digest(bytes));
    }

    public boolean matches(String password, String stored) {
        byte[] bytes = password.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > 72) {
            return stored.startsWith(LONG_PASSWORD_PREFIX)
                    && bcrypt.matches(digest(bytes), stored.substring(LONG_PASSWORD_PREFIX.length()));
        }
        return !stored.startsWith(LONG_PASSWORD_PREFIX) && bcrypt.matches(password, stored);
    }

    private String digest(byte[] bytes) {
        try {
            return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable");
        }
    }
}
