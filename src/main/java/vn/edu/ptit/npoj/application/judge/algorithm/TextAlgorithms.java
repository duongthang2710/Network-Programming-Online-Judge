package vn.edu.ptit.npoj.application.judge.algorithm;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

public final class TextAlgorithms {
    private static final Pattern EMAIL = Pattern.compile(
            "(?i)(?<![\\p{L}\\p{N}._%+-])[\\p{L}\\p{N}._%+-]+@[\\p{L}\\p{N}.-]+\\.[a-z]{2,}(?![\\p{L}\\p{N}._%+-])");
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)(?:\\+?\\d[\\d .-]{7,}\\d)(?!\\d)");
    private static final Pattern SECRET = Pattern.compile(
            "(?i)\\b(?:token|api[_-]?key)\\s*[:=]\\s*[^\\s,;]+");
    private static final Pattern LAB_EMAIL = Pattern.compile(
            "(?i)(?<![a-z0-9._%+-])[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}(?![a-z0-9._%+-])");
    private static final Pattern LAB_PHONE = Pattern.compile("(?<!\\d)0\\d{9}(?!\\d)");
    private static final Pattern LAB_TOKEN = Pattern.compile("(?i)\\btoken=[^\\s,;|]+");

    private TextAlgorithms() {
    }

    public static String normalizeWords(String value) {
        if (value == null) throw new IllegalArgumentException("Text is required");
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim()
                .replaceAll(" +", " ");
    }

    public static String slug(String value) {
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D');
        return normalizeWords(decomposed).replace(' ', '-');
    }

    public static String maskSensitive(String value) {
        if (value == null) throw new IllegalArgumentException("Text is required");
        String masked = EMAIL.matcher(value).replaceAll("[REDACTED]");
        masked = PHONE.matcher(masked).replaceAll("[REDACTED]");
        return SECRET.matcher(masked).replaceAll("[REDACTED]");
    }

    public static String maskNetworkLabSensitive(String value) {
        if (value == null) throw new IllegalArgumentException("Text is required");
        String masked = LAB_EMAIL.matcher(value).replaceAll("[EMAIL]");
        masked = LAB_PHONE.matcher(masked).replaceAll("[PHONE]");
        return LAB_TOKEN.matcher(masked).replaceAll("token=[TOKEN]");
    }

    public static List<Integer> kmpOccurrences(String text, String pattern) {
        if (text == null || pattern == null || pattern.isEmpty()) {
            throw new IllegalArgumentException("Text and non-empty pattern are required");
        }
        int[] prefix = new int[pattern.length()];
        for (int index = 1, matched = 0; index < pattern.length(); index++) {
            while (matched > 0 && pattern.charAt(index) != pattern.charAt(matched)) {
                matched = prefix[matched - 1];
            }
            if (pattern.charAt(index) == pattern.charAt(matched)) matched++;
            prefix[index] = matched;
        }
        List<Integer> occurrences = new ArrayList<>();
        for (int index = 0, matched = 0; index < text.length(); index++) {
            while (matched > 0 && text.charAt(index) != pattern.charAt(matched)) {
                matched = prefix[matched - 1];
            }
            if (text.charAt(index) == pattern.charAt(matched)) matched++;
            if (matched == pattern.length()) {
                occurrences.add(index - pattern.length() + 1);
                matched = prefix[matched - 1];
            }
        }
        return List.copyOf(occurrences);
    }

    public static int editDistance(String first, String second) {
        if (first == null || second == null) throw new IllegalArgumentException("Both strings are required");
        if (first.length() < second.length()) return editDistance(second, first);
        int[] previous = new int[second.length() + 1];
        for (int index = 0; index <= second.length(); index++) previous[index] = index;
        for (int left = 1; left <= first.length(); left++) {
            int[] current = new int[second.length() + 1];
            current[0] = left;
            for (int right = 1; right <= second.length(); right++) {
                int substitution = previous[right - 1]
                        + (first.charAt(left - 1) == second.charAt(right - 1) ? 0 : 1);
                current[right] = Math.min(substitution,
                        Math.min(previous[right] + 1, current[right - 1] + 1));
            }
            previous = current;
        }
        return previous[second.length()];
    }

    public static List<List<String>> groupAnagrams(List<String> words) {
        if (words == null) throw new IllegalArgumentException("Words are required");
        Map<String, List<String>> groups = new TreeMap<>();
        for (String word : words) {
            if (word == null) throw new IllegalArgumentException("Words must not contain null");
            char[] signature = word.toLowerCase(Locale.ROOT).toCharArray();
            Arrays.sort(signature);
            groups.computeIfAbsent(new String(signature), ignored -> new ArrayList<>()).add(word);
        }
        return groups.values().stream()
                .map(group -> group.stream().sorted(String.CASE_INSENSITIVE_ORDER.thenComparing(String::compareTo)).toList())
                .toList();
    }

    public static Map<String, Integer> bigramCounts(String value) {
        String normalized = normalizeWords(value);
        Map<String, Integer> counts = new TreeMap<>();
        if (normalized.isEmpty()) return counts;
        String[] words = normalized.split(" ");
        for (int index = 1; index < words.length; index++) {
            counts.merge(words[index - 1] + " " + words[index], 1, Integer::sum);
        }
        return Map.copyOf(counts);
    }
}
