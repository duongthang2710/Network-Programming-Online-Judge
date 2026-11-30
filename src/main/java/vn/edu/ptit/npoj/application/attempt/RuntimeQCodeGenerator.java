package vn.edu.ptit.npoj.application.attempt;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

@Component
public class RuntimeQCodeGenerator {

    private static final char[] ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789".toCharArray();
    private static final int LENGTH = 8;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generate() {
        char[] token = new char[LENGTH];
        for (int index = 0; index < token.length; index++) {
            token[index] = ALPHABET[secureRandom.nextInt(ALPHABET.length)];
        }
        return new String(token);
    }

    public long nextSeed() {
        return secureRandom.nextLong();
    }
}
