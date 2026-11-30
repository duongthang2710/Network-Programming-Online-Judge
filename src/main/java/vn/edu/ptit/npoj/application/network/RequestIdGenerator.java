package vn.edu.ptit.npoj.application.network;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

@Component
public class RequestIdGenerator {

    private static final char[] ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789".toCharArray();
    private final SecureRandom random = new SecureRandom();

    public String generate() {
        char[] value = new char[8];
        for (int index = 0; index < value.length; index++) {
            value[index] = ALPHABET[random.nextInt(ALPHABET.length)];
        }
        return new String(value);
    }
}
