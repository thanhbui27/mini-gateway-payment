package com.example.payment.common.util;

import java.security.SecureRandom;
import java.time.Instant;

/**
 * Generates human-readable unique business codes (transaction/payment codes).
 */
public final class CodeGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private CodeGenerator() {
    }

    public static String generate(String prefix) {
        StringBuilder sb = new StringBuilder(prefix).append('-');
        sb.append(Long.toString(Instant.now().toEpochMilli(), 36).toUpperCase());
        sb.append('-');
        for (int i = 0; i < 6; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
