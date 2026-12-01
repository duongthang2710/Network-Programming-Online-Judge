package vn.edu.ptit.npoj.application.judge.algorithm;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class CryptoAlgorithms {
    private CryptoAlgorithms() {
    }

    public static String sha256Hex(String value) {
        return HexFormat.of().formatHex(digest(value.getBytes(StandardCharsets.UTF_8)));
    }

    public static String hmacSha256Hex(String secret, String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HmacSHA256 is unavailable", exception);
        }
    }

    public static String crc32Hex(byte[] value) {
        if (value == null) throw new IllegalArgumentException("CRC32 input is required");
        var crc = new CRC32();
        crc.update(value);
        return "%08x".formatted(crc.getValue());
    }

    public static String merkleRootHex(List<String> leaves) {
        if (leaves == null || leaves.isEmpty()) throw new IllegalArgumentException("Merkle leaves are required");
        List<byte[]> level = leaves.stream()
                .map(value -> digest(value.getBytes(StandardCharsets.UTF_8)))
                .map(byte[]::clone)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        while (level.size() > 1) {
            List<byte[]> next = new ArrayList<>((level.size() + 1) / 2);
            for (int index = 0; index < level.size(); index += 2) {
                byte[] left = level.get(index);
                byte[] right = level.get(Math.min(index + 1, level.size() - 1));
                next.add(digest(ByteBuffer.allocate(left.length + right.length).put(left).put(right).array()));
            }
            level = next;
        }
        return HexFormat.of().formatHex(level.getFirst());
    }

    public static boolean hasRepeatedSubstring(String value, int length) {
        if (value == null || length < 1 || length > value.length()) return false;
        final long base = 911_382_323L;
        final long modulus = 1_000_000_007L;
        long power = 1;
        long hash = 0;
        for (int index = 0; index < length; index++) {
            hash = (hash * base + value.charAt(index)) % modulus;
            if (index + 1 < length) power = power * base % modulus;
        }
        Map<Long, List<Integer>> startsByHash = new HashMap<>();
        startsByHash.computeIfAbsent(hash, ignored -> new ArrayList<>()).add(0);
        for (int start = 1; start + length <= value.length(); start++) {
            hash = (hash - value.charAt(start - 1) * power % modulus + modulus) % modulus;
            hash = (hash * base + value.charAt(start + length - 1)) % modulus;
            List<Integer> previousStarts = startsByHash.computeIfAbsent(hash, ignored -> new ArrayList<>());
            for (int previous : previousStarts) {
                if (value.regionMatches(previous, value, start, length)) return true;
            }
            previousStarts.add(start);
        }
        return false;
    }

    private static byte[] digest(byte[] value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
