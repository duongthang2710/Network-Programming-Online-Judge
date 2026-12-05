package vn.edu.ptit.npoj.application.judge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

/** Legacy SOAP 1.1 profiles historically labelled WS in the question bank. */
@Component
public class LegacyWebServiceQuestionFamily implements QuestionHandlerFamily {
    private static final String ITEMS = "\u001e";
    private static final Map<ProtocolType, List<String>> ALIASES = Map.of(
            ProtocolType.WS_DATA, List.of("JNP-961", "JNP-1411", "JNP-1412", "JNP-1413",
                    "JNP-1414", "JNP-1415", "JNP-1416", "JNP-1417", "JNP-1418", "JNP-1419", "JNP-1420"),
            ProtocolType.WS_CHARACTER, range(1421, 1429)
    );

    @Override public String name() { return "legacy-web-service"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        List<QuestionHandler> handlers = new ArrayList<>();
        ALIASES.forEach((protocol, aliases) -> aliases.forEach(alias -> handlers.add(
                new DeclarativeQuestionHandler(alias, protocol, generator(alias),
                        AnswerComparators.exactText()))));
        return List.copyOf(handlers);
    }

    private static LongFunction<GeneratedChallenge> generator(String alias) {
        return seed -> generate(alias, new SplittableRandom(seed));
    }

    private static GeneratedChallenge generate(String alias, SplittableRandom random) {
        return switch (alias) {
            case "JNP-961" -> largestConcatenation(random);
            case "JNP-1411" -> sum(random);
            case "JNP-1412" -> sortedEvens(random);
            case "JNP-1413" -> sortedItems(random);
            case "JNP-1414" -> distinct(random);
            case "JNP-1415" -> swapPairs(random);
            case "JNP-1416" -> binaryItems(random);
            case "JNP-1417" -> factorItems(random);
            case "JNP-1418" -> baseItems(random);
            case "JNP-1419" -> fraction(random);
            case "JNP-1420" -> divisors(random);
            case "JNP-1421" -> sortedCharacters(random);
            case "JNP-1422" -> rotateCharacters(random);
            case "JNP-1423" -> namingStyles(random);
            case "JNP-1424" -> reverseLetters(random);
            case "JNP-1425" -> longestShortest(random, false);
            case "JNP-1426" -> longestShortest(random, true);
            case "JNP-1427" -> sortByLength(random);
            case "JNP-1428" -> splitVowelParity(random);
            case "JNP-1429" -> sortByVowelCount(random);
            default -> throw new IllegalArgumentException("Unsupported legacy WS alias " + alias);
        };
    }

    private static GeneratedChallenge largestConcatenation(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(4, 9), 1, 100);
        List<String> parts = Arrays.stream(values).mapToObj(String::valueOf).collect(Collectors.toList());
        parts.sort((left, right) -> (right + left).compareTo(left + right));
        return challenge(csv(values), String.join("", parts));
    }

    private static GeneratedChallenge sum(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(5, 12), -30, 80);
        return challenge(csv(values), Integer.toString(Arrays.stream(values).sum()));
    }

    private static GeneratedChallenge sortedEvens(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(7, 14), -20, 80);
        return challenge(csv(values), array(Arrays.stream(values).filter(value -> value % 2 == 0).sorted().toArray()));
    }

    private static GeneratedChallenge sortedItems(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(7, 14), 0, 20);
        int[] sorted = values.clone(); Arrays.sort(sorted);
        return challenge(csv(values), Arrays.stream(sorted).mapToObj(String::valueOf)
                .collect(Collectors.joining(ITEMS)));
    }

    private static GeneratedChallenge distinct(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(8, 16), 0, 20);
        LinkedHashSet<Integer> unique = new LinkedHashSet<>();
        for (int value : values) unique.add(value);
        return challenge(csv(values), unique.stream().map(String::valueOf)
                .collect(Collectors.joining(",", "[", "]")));
    }

    private static GeneratedChallenge swapPairs(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(6, 13), -20, 80);
        int[] answer = values.clone();
        for (int index = 0; index + 1 < answer.length; index += 2) {
            int swap = answer[index]; answer[index] = answer[index + 1]; answer[index + 1] = swap;
        }
        return challenge(csv(values), array(answer));
    }

    private static GeneratedChallenge binaryItems(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(3, 8), 1, 256);
        return challenge(csv(values), Arrays.stream(values).mapToObj(Integer::toBinaryString)
                .collect(Collectors.joining(ITEMS)));
    }

    private static GeneratedChallenge factorItems(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(3, 7), 2, 100);
        return challenge(csv(values), Arrays.stream(values)
                .mapToObj(LegacyWebServiceQuestionFamily::factors).collect(Collectors.joining(ITEMS)));
    }

    private static GeneratedChallenge baseItems(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(2, 6), 1, 256);
        return challenge(csv(values), Arrays.stream(values)
                .mapToObj(value -> Integer.toBinaryString(value) + "|" + Integer.toHexString(value))
                .collect(Collectors.joining(ITEMS)));
    }

    private static GeneratedChallenge fraction(SplittableRandom random) {
        int hundredths = random.nextInt(1, 100);
        int divisor = gcd(hundredths, 100);
        int numerator = hundredths / divisor;
        int denominator = 100 / divisor;
        return challenge("DOUBLE:" + (hundredths / 100.0),
                "[" + numerator + "," + denominator + "]");
    }

    private static GeneratedChallenge divisors(SplittableRandom random) {
        int value = random.nextInt(6, 80);
        List<Integer> result = new ArrayList<>();
        for (int candidate = 1; candidate <= value; candidate++) if (value % candidate == 0) result.add(candidate);
        String answer = java.util.stream.Stream.concat(java.util.stream.Stream.of(result.size()), result.stream())
                .map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
        return challenge("DOUBLE:" + value + "." + random.nextInt(10, 100), answer);
    }

    private static GeneratedChallenge sortedCharacters(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(5, 12), 65, 123);
        int[] answer = values.clone(); Arrays.sort(answer);
        return challenge("CHAR_ARRAY:" + csv(values), array(answer));
    }

    private static GeneratedChallenge rotateCharacters(SplittableRandom random) {
        int[] values = ints(random, random.nextInt(5, 12), 65, 123);
        int[] answer = new int[values.length];
        answer[0] = values[values.length - 1];
        System.arraycopy(values, 0, answer, 1, values.length - 1);
        return challenge("CHAR_ARRAY:" + csv(values), array(answer));
    }

    private static GeneratedChallenge namingStyles(SplittableRandom random) {
        List<String> values = words(random, random.nextInt(3, 6));
        String payload = String.join(random.nextBoolean() ? " " : "_", values);
        String pascal = values.stream().map(LegacyWebServiceQuestionFamily::capitalize).collect(Collectors.joining());
        String camel = values.getFirst() + values.stream().skip(1)
                .map(LegacyWebServiceQuestionFamily::capitalize).collect(Collectors.joining());
        return challenge(payload, pascal + ITEMS + camel + ITEMS + String.join("_", values));
    }

    private static GeneratedChallenge reverseLetters(SplittableRandom random) {
        String letters = word(random, 7, 15);
        String payload = letters.substring(0, 3) + "@" + letters.substring(3) + "-" + random.nextInt(10, 100) + "!";
        return challenge(payload, new StringBuilder(letters).reverse().toString());
    }

    private static GeneratedChallenge longestShortest(SplittableRandom random, boolean arrayPayload) {
        List<String> values = words(random, random.nextInt(5, 10));
        String longest = values.getFirst();
        String shortest = values.getFirst();
        for (String value : values) {
            if (value.length() > longest.length()) longest = value;
            if (value.length() < shortest.length()) shortest = value;
        }
        String payload = (arrayPayload ? "STRING_ARRAY:" : "")
                + String.join(arrayPayload ? ITEMS : " ", values);
        return challenge(payload, longest + ";" + shortest);
    }

    private static GeneratedChallenge sortByLength(SplittableRandom random) {
        List<String> values = words(random, random.nextInt(5, 10));
        String payload = "STRING_ARRAY:" + String.join(ITEMS, values);
        values.sort(Comparator.comparingInt(String::length));
        return challenge(payload, String.join(ITEMS, values));
    }

    private static GeneratedChallenge splitVowelParity(SplittableRandom random) {
        List<String> values = words(random, random.nextInt(6, 11));
        String payload = "STRING_ARRAY:" + String.join(ITEMS, values);
        String even = values.stream().filter(value -> vowelCount(value) % 2 == 0).sorted()
                .collect(Collectors.joining(","));
        String odd = values.stream().filter(value -> vowelCount(value) % 2 != 0).sorted()
                .collect(Collectors.joining(","));
        return challenge(payload, even + ITEMS + odd);
    }

    private static GeneratedChallenge sortByVowelCount(SplittableRandom random) {
        List<String> values = words(random, random.nextInt(6, 11));
        String payload = "STRING_ARRAY:" + String.join(ITEMS, values);
        values.sort(Comparator.comparingInt(LegacyWebServiceQuestionFamily::vowelCount));
        return challenge(payload, String.join(ITEMS, values));
    }

    private static int[] ints(SplittableRandom random, int count, int minimum, int maximum) {
        int[] values = new int[count];
        for (int index = 0; index < count; index++) values[index] = random.nextInt(minimum, maximum);
        return values;
    }

    private static String csv(int[] values) {
        return Arrays.stream(values).mapToObj(String::valueOf).collect(Collectors.joining(","));
    }

    private static String array(int[] values) {
        return Arrays.stream(values).mapToObj(String::valueOf).collect(Collectors.joining(",", "[", "]"));
    }

    private static String factors(int value) {
        List<Integer> result = new ArrayList<>();
        int remaining = value;
        for (int divisor = 2; divisor * divisor <= remaining; divisor++) {
            while (remaining % divisor == 0) { result.add(divisor); remaining /= divisor; }
        }
        if (remaining > 1) result.add(remaining);
        return result.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }

    private static int gcd(int first, int second) {
        while (second != 0) { int next = first % second; first = second; second = next; }
        return Math.abs(first);
    }

    private static List<String> words(SplittableRandom random, int count) {
        List<String> values = new ArrayList<>();
        for (int index = 0; index < count; index++) values.add(word(random, 2, 10));
        return values;
    }

    private static String word(SplittableRandom random, int minimum, int maximum) {
        int length = random.nextInt(minimum, maximum);
        StringBuilder value = new StringBuilder(length);
        for (int index = 0; index < length; index++) value.append((char) ('a' + random.nextInt(26)));
        return value.toString();
    }

    private static String capitalize(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static int vowelCount(String value) {
        int count = 0;
        for (char item : value.toCharArray()) if ("aeiou".indexOf(item) >= 0) count++;
        return count;
    }

    private static List<String> range(int first, int last) {
        List<String> aliases = new ArrayList<>();
        for (int code = first; code <= last; code++) aliases.add("JNP-" + code);
        return List.copyOf(aliases);
    }

    private static GeneratedChallenge challenge(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }
}
