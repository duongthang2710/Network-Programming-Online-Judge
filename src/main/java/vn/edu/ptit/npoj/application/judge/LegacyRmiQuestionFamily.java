package vn.edu.ptit.npoj.application.judge;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

/** Compatibility profiles for the original RMI primitive/string contracts. */
@Component
public class LegacyRmiQuestionFamily implements QuestionHandlerFamily {
    private static final Map<ProtocolType, List<String>> ALIASES = Map.of(
            ProtocolType.RMI_BYTE, range(1311, 1320),
            ProtocolType.RMI_DATA, range(1321, 1330),
            ProtocolType.RMI_CHARACTER, range(1331, 1340)
    );

    @Override public String name() { return "legacy-rmi"; }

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
            case "JNP-1311" -> xorBytes(random);
            case "JNP-1312" -> caesarBytes(random);
            case "JNP-1313" -> rleBytes(random);
            case "JNP-1314" -> base64Bytes(random);
            case "JNP-1315" -> hexadecimalBytes(random);
            case "JNP-1316" -> octalBytes(random);
            case "JNP-1317" -> kthLargestByte(random);
            case "JNP-1318" -> evenOddBytes(random);
            case "JNP-1319" -> frequencyBytes(random, false);
            case "JNP-1320" -> frequencyBytes(random, true);
            case "JNP-1321" -> primesBelow(random);
            case "JNP-1322" -> kthSmallest(random);
            case "JNP-1323" -> primeFactors(random);
            case "JNP-1324" -> combinations(random);
            case "JNP-1325" -> meanAndDeviation(random);
            case "JNP-1326" -> squaresBelow(random);
            case "JNP-1327" -> palindromes(random);
            case "JNP-1328" -> pythagoreanTriples(random);
            case "JNP-1329" -> coinChange(random);
            case "JNP-1330" -> nextPermutation(random);
            case "JNP-1331" -> caesarCharacter(random);
            case "JNP-1332" -> vigenere(random);
            case "JNP-1333" -> xorCharacter(random);
            case "JNP-1334" -> base64Character(random);
            case "JNP-1335" -> uriCharacter(random);
            case "JNP-1336" -> romanToInteger(random);
            case "JNP-1337" -> integerToRoman(random);
            case "JNP-1338" -> characterFrequency(random);
            case "JNP-1339" -> jsonFields(random);
            case "JNP-1340" -> characterRunLength(random);
            default -> throw new IllegalArgumentException("Unsupported legacy RMI alias " + alias);
        };
    }

    private static GeneratedChallenge xorBytes(SplittableRandom random) {
        byte[] input = asciiWord(random, random.nextInt(5, 13)).getBytes(StandardCharsets.US_ASCII);
        byte[] key = "PTIT".getBytes(StandardCharsets.US_ASCII);
        byte[] output = new byte[input.length];
        for (int index = 0; index < input.length; index++) output[index] = (byte) (input[index] ^ key[index % key.length]);
        return bytes(csv(input), canonicalBytes(output));
    }

    private static GeneratedChallenge caesarBytes(SplittableRandom random) {
        byte[] input = asciiWord(random, random.nextInt(5, 13)).toUpperCase(Locale.ROOT)
                .getBytes(StandardCharsets.US_ASCII);
        byte[] output = new byte[input.length];
        for (int index = 0; index < input.length; index++) output[index] = (byte) (input[index] + input.length);
        return bytes(csv(input), canonicalBytes(output));
    }

    private static GeneratedChallenge rleBytes(SplittableRandom random) {
        var input = new java.io.ByteArrayOutputStream();
        var output = new java.io.ByteArrayOutputStream();
        int previous = -1;
        for (int group = 0; group < random.nextInt(3, 8); group++) {
            int value;
            do value = random.nextInt(1, 120); while (value == previous);
            previous = value;
            int count = random.nextInt(1, 6);
            for (int index = 0; index < count; index++) input.write(value);
            output.write(value);
            output.write(count);
        }
        return bytes(csv(input.toByteArray()), canonicalBytes(output.toByteArray()));
    }

    private static GeneratedChallenge base64Bytes(SplittableRandom random) {
        byte[] plain = asciiWord(random, random.nextInt(5, 15)).getBytes(StandardCharsets.US_ASCII);
        byte[] encoded = Base64.getEncoder().encode(plain);
        return bytes(csv(encoded), canonicalBytes(plain));
    }

    private static GeneratedChallenge hexadecimalBytes(SplittableRandom random) {
        byte[] input = randomBytes(random, random.nextInt(4, 11));
        String answer = java.util.stream.IntStream.range(0, input.length)
                .map(index -> Byte.toUnsignedInt(input[index]))
                .mapToObj(value -> String.format(Locale.ROOT, "%02x", value))
                .collect(Collectors.joining());
        return bytes(csv(input), answer);
    }

    private static GeneratedChallenge octalBytes(SplittableRandom random) {
        byte[] input = randomBytes(random, random.nextInt(4, 11));
        String answer = java.util.stream.IntStream.range(0, input.length)
                .map(index -> Byte.toUnsignedInt(input[index]))
                .mapToObj(value -> String.format(Locale.ROOT, "%03o", value))
                .collect(Collectors.joining());
        return bytes(csv(input), answer);
    }

    private static GeneratedChallenge kthLargestByte(SplittableRandom random) {
        int count = random.nextInt(6, 13);
        int[] data = distinctInts(random, count, 5, 100);
        int order = random.nextInt(2, Math.min(5, count) + 1);
        int[] sorted = data.clone();
        Arrays.sort(sorted);
        int selected = sorted[sorted.length - order];
        int position = 0;
        for (int index = 0; index < data.length; index++) if (data[index] == selected) position = index;
        int[] payload = Arrays.copyOf(data, data.length + 1);
        payload[data.length] = order;
        return bytes(csv(payload), canonicalBytes(new byte[]{(byte) selected, (byte) position}));
    }

    private static GeneratedChallenge evenOddBytes(SplittableRandom random) {
        int[] input = randomInts(random, random.nextInt(7, 15), 1, 100);
        int[] output = java.util.stream.IntStream.concat(Arrays.stream(input).filter(value -> value % 2 == 0),
                Arrays.stream(input).filter(value -> value % 2 != 0)).toArray();
        return bytes(csv(input), canonicalBytes(toBytes(output)));
    }

    private static GeneratedChallenge frequencyBytes(SplittableRandom random, boolean maximum) {
        int[] input = randomInts(random, random.nextInt(10, 20), 1, 10);
        LinkedHashMap<Integer, Integer> counts = new LinkedHashMap<>();
        for (int value : input) counts.merge(value, 1, Integer::sum);
        int selected = input[0];
        int selectedCount = counts.get(selected);
        for (var entry : counts.entrySet()) {
            if ((maximum && entry.getValue() > selectedCount)
                    || (!maximum && entry.getValue() < selectedCount)) {
                selected = entry.getKey();
                selectedCount = entry.getValue();
            }
        }
        return bytes(csv(input), canonicalBytes(new byte[]{(byte) selected, (byte) selectedCount}));
    }

    private static GeneratedChallenge primesBelow(SplittableRandom random) {
        int limit = random.nextInt(15, 80);
        List<Integer> values = new ArrayList<>();
        for (int value = 2; value < limit; value++) if (isPrime(value)) values.add(value);
        return data("INT:" + limit, list(values));
    }

    private static GeneratedChallenge kthSmallest(SplittableRandom random) {
        int[] values = distinctInts(random, random.nextInt(6, 12), -20, 80);
        int order = random.nextInt(1, values.length + 1);
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        return data("STRING:" + csv(values) + ";" + order, Integer.toString(sorted[order - 1]));
    }

    private static GeneratedChallenge primeFactors(SplittableRandom random) {
        int value = random.nextInt(20, 400);
        int remaining = value;
        List<Integer> factors = new ArrayList<>();
        for (int divisor = 2; divisor * divisor <= remaining; divisor++) {
            while (remaining % divisor == 0) {
                factors.add(divisor);
                remaining /= divisor;
            }
        }
        if (remaining > 1) factors.add(remaining);
        return data("INT:" + value, list(factors));
    }

    private static GeneratedChallenge combinations(SplittableRandom random) {
        int[] values = distinctInts(random, random.nextInt(4, 7), 1, 20);
        Arrays.sort(values);
        int size = random.nextInt(2, Math.min(4, values.length) + 1);
        List<List<Integer>> result = new ArrayList<>();
        combinations(values, size, 0, new ArrayList<>(), result);
        return data("STRING:" + csv(values) + ";" + size, nested(result));
    }

    private static GeneratedChallenge meanAndDeviation(SplittableRandom random) {
        double[] values = new double[random.nextInt(4, 9)];
        for (int index = 0; index < values.length; index++) values[index] = random.nextInt(1, 40);
        double mean = Arrays.stream(values).average().orElseThrow();
        double variance = Arrays.stream(values).map(value -> (value - mean) * (value - mean)).average().orElseThrow();
        String payload = Arrays.stream(values).mapToObj(value -> Integer.toString((int) value))
                .collect(Collectors.joining(","));
        return data("DOUBLE_ARRAY:" + payload,
                String.format(Locale.ROOT, "%.2f : %.2f", mean, Math.sqrt(variance)));
    }

    private static GeneratedChallenge squaresBelow(SplittableRandom random) {
        int limit = random.nextInt(15, 150);
        List<Integer> values = new ArrayList<>();
        for (int root = 1; root * root < limit; root++) values.add(root * root);
        return data("INT:" + limit, list(values));
    }

    private static GeneratedChallenge palindromes(SplittableRandom random) {
        int start = random.nextInt(1, 150);
        int end = start + random.nextInt(40, 150);
        List<Integer> values = new ArrayList<>();
        for (int value = start; value <= end; value++) {
            String text = Integer.toString(value);
            if (text.contentEquals(new StringBuilder(text).reverse())) values.add(value);
        }
        return data("STRING:" + start + ";" + end, list(values));
    }

    private static GeneratedChallenge pythagoreanTriples(SplittableRandom random) {
        int limit = random.nextInt(10, 31);
        List<List<Integer>> values = new ArrayList<>();
        for (int first = 1; first <= limit; first++) {
            for (int second = first + 1; second <= limit; second++) {
                for (int third = second + 1; third <= limit; third++) {
                    if (first * first + second * second == third * third) {
                        values.add(List.of(first, second, third));
                    }
                }
            }
        }
        return data("INT:" + limit, nested(values));
    }

    private static GeneratedChallenge coinChange(SplittableRandom random) {
        int amount = random.nextInt(12, 100);
        int remaining = amount;
        List<Integer> coins = new ArrayList<>();
        for (int denomination : new int[]{10, 5, 2, 1}) {
            while (remaining >= denomination) {
                coins.add(denomination);
                remaining -= denomination;
            }
        }
        return data("INT:" + amount, coins.size() + ";" + coins.stream()
                .map(String::valueOf).collect(Collectors.joining(",")));
    }

    private static GeneratedChallenge nextPermutation(SplittableRandom random) {
        int[] values;
        do values = distinctInts(random, random.nextInt(4, 8), 1, 30);
        while (!hasNextPermutation(values));
        int[] next = values.clone();
        int pivot = next.length - 2;
        while (next[pivot] >= next[pivot + 1]) pivot--;
        int successor = next.length - 1;
        while (next[successor] <= next[pivot]) successor--;
        swap(next, pivot, successor);
        for (int left = pivot + 1, right = next.length - 1; left < right; left++, right--) swap(next, left, right);
        return data("STRING:" + csv(values), csv(next));
    }

    private static GeneratedChallenge caesarCharacter(SplittableRandom random) {
        String plain;
        int shift;
        do {
            plain = randomWords(random, random.nextInt(2, 5));
            shift = plain.length() % 7;
        } while (shift == 0);
        return character(shiftLetters(plain, shift), plain);
    }

    private static GeneratedChallenge vigenere(SplittableRandom random) {
        String key = asciiWord(random, random.nextInt(3, 7)).toUpperCase(Locale.ROOT);
        String input = asciiWord(random, random.nextInt(6, 14)).toUpperCase(Locale.ROOT);
        StringBuilder output = new StringBuilder();
        for (int index = 0; index < input.length(); index++) {
            int shift = key.charAt(index % key.length()) - 'A';
            output.append((char) ('A' + (input.charAt(index) - 'A' + shift) % 26));
        }
        return character(key + ";" + input, output.toString());
    }

    private static GeneratedChallenge xorCharacter(SplittableRandom random) {
        String key = asciiWord(random, random.nextInt(2, 6)).toUpperCase(Locale.ROOT);
        String value = asciiWord(random, random.nextInt(6, 14));
        return character(key + ";" + value, xorText(value, key));
    }

    private static GeneratedChallenge base64Character(SplittableRandom random) {
        String value = randomWords(random, random.nextInt(1, 4));
        return character(value, Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8)));
    }

    private static GeneratedChallenge uriCharacter(SplittableRandom random) {
        String[] values = {"lập trình mạng/java", "dữ liệu đầu vào/api", "kết nối máy chủ/rmi"};
        String value = values[random.nextInt(values.length)] + " " + random.nextInt(10, 100);
        return character(value, uri(value));
    }

    private static GeneratedChallenge romanToInteger(SplittableRandom random) {
        int value = random.nextInt(1, 4_000);
        return character(toRoman(value), Integer.toString(value));
    }

    private static GeneratedChallenge integerToRoman(SplittableRandom random) {
        int value = random.nextInt(1, 4_000);
        return character(Integer.toString(value), toRoman(value));
    }

    private static GeneratedChallenge characterFrequency(SplittableRandom random) {
        String value = asciiWord(random, random.nextInt(8, 18));
        LinkedHashMap<Character, Integer> counts = new LinkedHashMap<>();
        for (char item : value.toCharArray()) counts.merge(item, 1, Integer::sum);
        String answer = counts.entrySet().stream().map(entry -> entry.getKey() + ":" + entry.getValue())
                .collect(Collectors.joining(","));
        return character(value, answer);
    }

    private static GeneratedChallenge jsonFields(SplittableRandom random) {
        String name = asciiWord(random, random.nextInt(4, 10));
        int port = random.nextInt(1_000, 10_000);
        return character("{\"name\":\"" + name + "\",\"port\":" + port + "}",
                "name: " + name + "; port: " + port);
    }

    private static GeneratedChallenge characterRunLength(SplittableRandom random) {
        String value = randomRuns(random);
        StringBuilder answer = new StringBuilder();
        for (int start = 0; start < value.length();) {
            int end = start + 1;
            while (end < value.length() && value.charAt(end) == value.charAt(start)) end++;
            answer.append(value.charAt(start)).append(end - start);
            start = end;
        }
        return character(value, answer.toString());
    }

    private static GeneratedChallenge bytes(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }

    private static GeneratedChallenge data(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }

    private static GeneratedChallenge character(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }

    private static String rawBytes(int... values) {
        byte[] bytes = new byte[values.length];
        for (int index = 0; index < values.length; index++) bytes[index] = (byte) values[index];
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String xor(byte[] input, String key) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[input.length];
        for (int index = 0; index < input.length; index++) {
            result[index] = (byte) (input[index] ^ keyBytes[index % keyBytes.length]);
        }
        return new String(result, StandardCharsets.UTF_8);
    }

    private static String xorText(String value, String key) {
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < value.length(); index++) {
            result.append((char) (value.charAt(index) ^ key.charAt(index % key.length())));
        }
        return result.toString();
    }

    private static String csv(String value) {
        StringBuilder result = new StringBuilder();
        for (byte item : value.getBytes(StandardCharsets.UTF_8)) {
            if (!result.isEmpty()) result.append(',');
            result.append(Byte.toUnsignedInt(item));
        }
        return result.toString();
    }

    private static String uri(String value) {
        try {
            return new URI(null, null, value, null).toASCIIString();
        } catch (java.net.URISyntaxException exception) {
            throw new IllegalArgumentException(exception);
        }
    }

    private static String asciiWord(SplittableRandom random, int length) {
        String alphabet = "abcdefghijklmnopqrstuvwxyz";
        StringBuilder value = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            value.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return value.toString();
    }

    private static String randomWords(SplittableRandom random, int count) {
        List<String> values = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            values.add(asciiWord(random, random.nextInt(3, 9)));
        }
        return String.join(" ", values);
    }

    private static byte[] randomBytes(SplittableRandom random, int count) {
        byte[] values = new byte[count];
        for (int index = 0; index < count; index++) values[index] = (byte) random.nextInt(256);
        return values;
    }

    private static int[] randomInts(
            SplittableRandom random, int count, int minimum, int maximumExclusive
    ) {
        int[] values = new int[count];
        for (int index = 0; index < count; index++) values[index] = random.nextInt(minimum, maximumExclusive);
        return values;
    }

    private static int[] distinctInts(
            SplittableRandom random, int count, int minimum, int maximumExclusive
    ) {
        java.util.LinkedHashSet<Integer> values = new java.util.LinkedHashSet<>();
        while (values.size() < count) values.add(random.nextInt(minimum, maximumExclusive));
        return values.stream().mapToInt(Integer::intValue).toArray();
    }

    private static byte[] toBytes(int[] values) {
        byte[] result = new byte[values.length];
        for (int index = 0; index < values.length; index++) result[index] = (byte) values[index];
        return result;
    }

    private static String csv(byte[] values) {
        return java.util.stream.IntStream.range(0, values.length)
                .map(index -> Byte.toUnsignedInt(values[index]))
                .mapToObj(String::valueOf).collect(Collectors.joining(","));
    }

    private static String csv(int[] values) {
        return Arrays.stream(values).mapToObj(String::valueOf).collect(Collectors.joining(","));
    }

    private static String canonicalBytes(byte[] values) {
        boolean printable = true;
        for (byte value : values) {
            int unsigned = Byte.toUnsignedInt(value);
            if (unsigned < 32 || unsigned > 126) {
                printable = false;
                break;
            }
        }
        return printable ? new String(values, StandardCharsets.US_ASCII) : csv(values);
    }

    private static boolean isPrime(int value) {
        if (value < 2) return false;
        for (int divisor = 2; divisor * divisor <= value; divisor++) {
            if (value % divisor == 0) return false;
        }
        return true;
    }

    private static String list(List<Integer> values) {
        return values.stream().map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
    }

    private static String nested(List<List<Integer>> values) {
        return values.stream().map(LegacyRmiQuestionFamily::list)
                .collect(Collectors.joining(",", "[", "]"));
    }

    private static void combinations(
            int[] values, int size, int start, List<Integer> current, List<List<Integer>> output
    ) {
        if (current.size() == size) {
            output.add(List.copyOf(current));
            return;
        }
        for (int index = start; index <= values.length - (size - current.size()); index++) {
            current.add(values[index]);
            combinations(values, size, index + 1, current, output);
            current.removeLast();
        }
    }

    private static boolean hasNextPermutation(int[] values) {
        for (int index = values.length - 2; index >= 0; index--) {
            if (values[index] < values[index + 1]) return true;
        }
        return false;
    }

    private static void swap(int[] values, int first, int second) {
        int swap = values[first]; values[first] = values[second]; values[second] = swap;
    }

    private static String shiftLetters(String value, int shift) {
        StringBuilder output = new StringBuilder(value.length());
        for (char item : value.toCharArray()) {
            if (item >= 'a' && item <= 'z') output.append((char) ('a' + (item - 'a' + shift) % 26));
            else if (item >= 'A' && item <= 'Z') output.append((char) ('A' + (item - 'A' + shift) % 26));
            else output.append(item);
        }
        return output.toString();
    }

    private static String toRoman(int value) {
        int[] numbers = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] symbols = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder output = new StringBuilder();
        int remaining = value;
        for (int index = 0; index < numbers.length; index++) {
            while (remaining >= numbers[index]) {
                output.append(symbols[index]);
                remaining -= numbers[index];
            }
        }
        return output.toString();
    }

    private static String randomRuns(SplittableRandom random) {
        StringBuilder value = new StringBuilder();
        char previous = 0;
        for (int group = 0; group < random.nextInt(4, 9); group++) {
            char item;
            do item = (char) ('a' + random.nextInt(10)); while (item == previous);
            previous = item;
            value.append(String.valueOf(item).repeat(random.nextInt(1, 6)));
        }
        return value.toString();
    }

    private static List<String> range(int first, int last) {
        List<String> aliases = new ArrayList<>();
        for (int code = first; code <= last; code++) aliases.add("JNP-" + code);
        return List.copyOf(aliases);
    }
}
