package vn.edu.ptit.npoj.application.judge;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.zip.CRC32;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

/** Built-in compatibility profiles for the original PTIT socket question bank. */
@Component
public class LegacySocketQuestionFamily implements QuestionHandlerFamily {
    private static final Map<ProtocolType, List<String>> ALIASES = Map.ofEntries(
            Map.entry(ProtocolType.TCP_BYTE_RAW,
                    List.of("JNP-700", "JNP-701", "JNP-702", "JNP-704", "JNP-705", "JNP-982", "JNP-994")),
            Map.entry(ProtocolType.TCP_CHARACTER,
                    List.of("JNP-600", "JNP-721", "JNP-915", "JNP-916", "JNP-989", "JNP-990", "JNP-1447", "JNP-1448")),
            Map.entry(ProtocolType.TCP_DATA,
                    List.of("JNP-800", "JNP-914", "JNP-981", "JNP-988", "JNP-995", "JNP-996", "JNP-1446")),
            Map.entry(ProtocolType.TCP_GZIP,
                    List.of("JNP-1441", "JNP-1442", "JNP-1443", "JNP-1444", "JNP-1445")),
            Map.entry(ProtocolType.TCP_NIO,
                    List.of("JNP-1451", "JNP-1452", "JNP-1453", "JNP-1454", "JNP-1455")),
            Map.entry(ProtocolType.UDP_DATA,
                    List.of("JNP-801", "JNP-802", "JNP-934", "JNP-987", "JNP-991", "JNP-992", "JNP-997", "JNP-999", "JNP-1450")),
            Map.entry(ProtocolType.UDP_STRING,
                    List.of("JNP-803", "JNP-935", "JNP-936", "JNP-993", "JNP-998"))
    );

    @Override public String name() { return "legacy-socket"; }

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
            case "JNP-600" -> educationDomains(random);
            case "JNP-700" -> integerSum(random);
            case "JNP-701" -> minimumGap(random);
            case "JNP-702" -> secondLargest(random);
            case "JNP-704" -> longestIncreasingSubsequence(random);
            case "JNP-705" -> longestUniqueSubstring(random);
            case "JNP-721" -> repeatedCharacters(random);
            case "JNP-800" -> sumAndProduct(random);
            case "JNP-801" -> missingNumbers(random, false);
            case "JNP-802" -> missingNumbers(random, true);
            case "JNP-803" -> mostFrequentPositions(random);
            case "JNP-914" -> tcpCaesar(random);
            case "JNP-915", "JNP-935" -> lettersOnly(random);
            case "JNP-916" -> removeCharacters(random);
            case "JNP-936" -> removeCharacters(random);
            case "JNP-934" -> udpCaesar(random);
            case "JNP-981" -> diceProbabilities(random);
            case "JNP-982" -> parityPartition(random);
            case "JNP-987" -> secondExtremes(random);
            case "JNP-988" -> statistics(random);
            case "JNP-989" -> longestWord(random);
            case "JNP-990" -> dictionaryWords(random);
            case "JNP-991" -> digitSum(random);
            case "JNP-992" -> firstPrimes(random);
            case "JNP-993" -> runLength(randomTextWithRuns(random));
            case "JNP-994" -> collatz(random);
            case "JNP-995" -> numberBases(random, false);
            case "JNP-996" -> numberBases(random, true);
            case "JNP-997" -> sortedCsvWords(random);
            case "JNP-998" -> binarySum(random);
            case "JNP-999" -> slidingWindowMaximum(random);
            case "JNP-1441" -> normalizeText(random);
            case "JNP-1442" -> crcWords(randomWords(random, random.nextInt(3, 7)));
            case "JNP-1443" -> reverseBase64(randomWords(random, random.nextInt(2, 5)));
            case "JNP-1444" -> sortedCharacters(random);
            case "JNP-1445" -> utf8Envelope(randomUnicodeText(random));
            case "JNP-1446" -> reverseBlocks(random);
            case "JNP-1447" -> wordsByLength(random);
            case "JNP-1448" -> reverseRunLength(random);
            case "JNP-1450" -> bigIntegerPair(random);
            case "JNP-1451" -> httpFrames(random);
            case "JNP-1452" -> formFrames(random);
            case "JNP-1453" -> logFrames(random);
            case "JNP-1454" -> auditFrames(random);
            case "JNP-1455" -> jsonFrames(random);
            default -> throw new IllegalArgumentException("Unsupported legacy socket alias " + alias);
        };
    }

    private static GeneratedChallenge educationDomains(SplittableRandom random) {
        String[] suffixes = {"edu", "com", "vn", "io"};
        List<String> domains = new ArrayList<>();
        List<String> selected = new ArrayList<>();
        int count = random.nextInt(6, 11);
        for (int index = 0; index < count; index++) {
            String suffix = index < 2 ? "edu" : suffixes[random.nextInt(suffixes.length)];
            String domain = word(random, 4, 11) + "." + suffix;
            domains.add(domain);
            if (suffix.equals("edu")) selected.add(domain);
        }
        shuffle(domains, random);
        selected = domains.stream().filter(value -> value.endsWith(".edu")).toList();
        return challenge(String.join(", ", domains), String.join(", ", selected));
    }

    private static GeneratedChallenge integerSum(SplittableRandom random) {
        int[] values = randomInts(random, random.nextInt(5, 13), -40, 101);
        return challenge(join(values, "|"), Integer.toString(Arrays.stream(values).sum()));
    }

    private static GeneratedChallenge minimumGap(SplittableRandom random) {
        int[] values = distinctInts(random, random.nextInt(6, 13), 0, 150);
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        int gap = Integer.MAX_VALUE;
        int first = 0;
        int second = 0;
        for (int index = 1; index < sorted.length; index++) {
            int current = sorted[index] - sorted[index - 1];
            if (current < gap) {
                gap = current;
                first = sorted[index - 1];
                second = sorted[index];
            }
        }
        return challenge(join(values, ","), gap + "," + first + "," + second);
    }

    private static GeneratedChallenge secondLargest(SplittableRandom random) {
        int[] values = distinctInts(random, random.nextInt(6, 13), -40, 160);
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        int value = sorted[sorted.length - 2];
        int position = -1;
        for (int index = 0; index < values.length; index++) if (values[index] == value) position = index;
        return challenge(join(values, ","), value + "," + position);
    }

    private static GeneratedChallenge longestIncreasingSubsequence(SplittableRandom random) {
        int[] values = randomInts(random, random.nextInt(7, 14), 0, 60);
        int[] length = new int[values.length];
        int[] previous = new int[values.length];
        Arrays.fill(length, 1);
        Arrays.fill(previous, -1);
        int end = 0;
        for (int index = 0; index < values.length; index++) {
            for (int candidate = 0; candidate < index; candidate++) {
                if (values[candidate] < values[index] && length[candidate] + 1 > length[index]) {
                    length[index] = length[candidate] + 1;
                    previous[index] = candidate;
                }
            }
            if (length[index] > length[end]) end = index;
        }
        List<Integer> sequence = new ArrayList<>();
        for (int cursor = end; cursor >= 0; cursor = previous[cursor]) {
            sequence.add(values[cursor]);
            if (previous[cursor] < 0) break;
        }
        java.util.Collections.reverse(sequence);
        return challenge(join(values, ","), sequence.stream().map(String::valueOf)
                .collect(Collectors.joining(",")) + ";" + sequence.size());
    }

    private static GeneratedChallenge longestUniqueSubstring(SplittableRandom random) {
        String value = randomLetters(random, random.nextInt(12, 25));
        int bestStart = 0;
        int bestLength = 0;
        int start = 0;
        Map<Character, Integer> last = new java.util.HashMap<>();
        for (int index = 0; index < value.length(); index++) {
            char item = value.charAt(index);
            if (last.getOrDefault(item, -1) >= start) start = last.get(item) + 1;
            last.put(item, index);
            if (index - start + 1 > bestLength) {
                bestStart = start;
                bestLength = index - start + 1;
            }
        }
        String answer = value.substring(bestStart, bestStart + bestLength);
        return challenge(value, answer + ";" + bestLength);
    }

    private static GeneratedChallenge repeatedCharacters(SplittableRandom random) {
        String value;
        LinkedHashMap<Character, Integer> counts;
        do {
            value = randomAlphaNumeric(random, random.nextInt(14, 26));
            counts = characterCounts(value);
        } while (counts.values().stream().noneMatch(count -> count > 1));
        StringBuilder answer = new StringBuilder();
        counts.forEach((item, count) -> {
            if (count > 1) answer.append(item).append(':').append(count).append(',');
        });
        return challenge(value, answer.toString());
    }

    private static GeneratedChallenge sumAndProduct(SplittableRandom random) {
        int first = random.nextInt(2, 31);
        int second = random.nextInt(2, 31);
        return challenge(first + "," + second, (first + second) + ";" + (first * second));
    }

    private static GeneratedChallenge missingNumbers(SplittableRandom random, boolean duplicates) {
        int limit = random.nextInt(7, 16);
        TreeSet<Integer> present = new TreeSet<>();
        List<Integer> missing = new ArrayList<>();
        for (int value = 1; value <= limit; value++) {
            if (random.nextInt(4) == 0) missing.add(value); else present.add(value);
        }
        if (missing.isEmpty()) {
            missing.add(limit);
            present.remove(limit);
        }
        List<Integer> values = new ArrayList<>(present);
        if (duplicates && !values.isEmpty()) values.add(values.get(random.nextInt(values.size())));
        shuffle(values, random);
        return challenge(limit + ";" + values.stream().map(String::valueOf).collect(Collectors.joining(",")),
                missing.stream().map(String::valueOf).collect(Collectors.joining(",")));
    }

    private static GeneratedChallenge mostFrequentPositions(SplittableRandom random) {
        char winner = (char) ('a' + random.nextInt(26));
        StringBuilder value = new StringBuilder(randomLetters(random, random.nextInt(12, 20)));
        for (int count = 0; count < 5; count++) value.insert(random.nextInt(value.length() + 1), winner);
        LinkedHashMap<Character, Integer> counts = characterCounts(value.toString());
        char selected = value.charAt(0);
        int maximum = -1;
        for (var item : counts.entrySet()) {
            if (item.getValue() > maximum) {
                selected = item.getKey();
                maximum = item.getValue();
            }
        }
        StringBuilder positions = new StringBuilder();
        for (int index = 0; index < value.length(); index++) {
            if (value.charAt(index) == selected) positions.append(index + 1).append(',');
        }
        return challenge(value.toString(), selected + ":" + positions);
    }

    private static GeneratedChallenge tcpCaesar(SplittableRandom random) {
        int shift = random.nextInt(1, 10);
        String plain = randomWords(random, random.nextInt(2, 5));
        String cipher = caesar(plain, shift);
        return challenge(cipher + ";" + shift, plain);
    }

    private static GeneratedChallenge udpCaesar(SplittableRandom random) {
        int shift = random.nextInt(1, 10);
        String plain = titleCase(randomWords(random, random.nextInt(2, 5)));
        return challenge(caesar(plain, shift) + ";" + shift, plain);
    }

    private static GeneratedChallenge lettersOnly(SplittableRandom random) {
        String letters = randomLetters(random, random.nextInt(8, 15));
        char[] noise = {'1', '!', '-', '2', '@', '_'};
        StringBuilder payload = new StringBuilder();
        for (int index = 0; index < letters.length(); index++) {
            if (random.nextBoolean()) payload.append(noise[random.nextInt(noise.length)]);
            char item = letters.charAt(index);
            payload.append(random.nextBoolean() ? Character.toUpperCase(item) : item);
        }
        String answer = payload.chars().filter(Character::isLetter)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
        return challenge(payload.toString(), answer);
    }

    private static GeneratedChallenge diceProbabilities(SplittableRandom random) {
        int[] values = randomInts(random, random.nextInt(12, 31), 1, 7);
        int[] counts = new int[6];
        for (int value : values) counts[value - 1]++;
        String answer = Arrays.stream(counts).mapToObj(count -> Float.toString((float) count / values.length))
                .collect(Collectors.joining(","));
        return challenge(join(values, ","), answer);
    }

    private static GeneratedChallenge parityPartition(SplittableRandom random) {
        int[] values = distinctInts(random, random.nextInt(7, 15), 0, 80);
        int[] even = Arrays.stream(values).filter(value -> value % 2 == 0).sorted().toArray();
        int[] odd = Arrays.stream(values).filter(value -> value % 2 != 0).sorted().toArray();
        return challenge(join(values, ","), Arrays.toString(even) + ";" + Arrays.toString(odd));
    }

    private static GeneratedChallenge secondExtremes(SplittableRandom random) {
        int[] values = distinctInts(random, random.nextInt(8, 18), -50, 151);
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        return challenge(join(values, ","), sorted[sorted.length - 2] + ";" + sorted[1]);
    }

    private static GeneratedChallenge statistics(SplittableRandom random) {
        int[] values = randomInts(random, random.nextInt(5, 11), 0, 31);
        int sum = Arrays.stream(values).sum();
        float average = (float) sum / values.length;
        float variance = 0;
        for (int value : values) {
            float difference = value - average;
            variance += difference * difference;
        }
        variance /= values.length;
        return challenge(join(values, ","), sum + ";" + average + ";" + variance);
    }

    private static GeneratedChallenge longestWord(SplittableRandom random) {
        List<String> words = words(random, random.nextInt(5, 10));
        String payload = String.join(" ", words);
        String longest = words.getFirst();
        for (String word : words) if (word.length() > longest.length()) longest = word;
        return challenge(payload, longest + ";" + payload.indexOf(longest));
    }

    private static GeneratedChallenge dictionaryWords(SplittableRandom random) {
        List<String> words = words(random, random.nextInt(5, 10));
        for (int index = 0; index < words.size(); index++) {
            if (random.nextBoolean()) words.set(index, titleCase(words.get(index)));
        }
        String payload = String.join(" ", words);
        List<String> sorted = new ArrayList<>(words);
        java.util.Collections.sort(sorted);
        return challenge(payload, String.join(" ", sorted));
    }

    private static GeneratedChallenge digitSum(SplittableRandom random) {
        long value = random.nextLong(100_000L, 1_000_000_000L);
        int sum = Long.toString(value).chars().map(item -> item - '0').sum();
        return challenge(Long.toString(value), Integer.toString(sum));
    }

    private static GeneratedChallenge firstPrimes(SplittableRandom random) {
        int count = random.nextInt(5, 16);
        List<Integer> primes = new ArrayList<>();
        for (int candidate = 2; primes.size() < count; candidate++) if (isPrime(candidate)) primes.add(candidate);
        return challenge(Integer.toString(count), primes.stream().map(String::valueOf)
                .collect(Collectors.joining(",")));
    }

    private static GeneratedChallenge runLength(String payload) {
        StringBuilder answer = new StringBuilder();
        for (int start = 0; start < payload.length();) {
            int end = start + 1;
            while (end < payload.length() && payload.charAt(end) == payload.charAt(start)) end++;
            answer.append(end - start).append(payload.charAt(start));
            start = end;
        }
        return challenge(payload, answer.toString());
    }

    private static GeneratedChallenge collatz(SplittableRandom random) {
        long value = random.nextInt(5, 80);
        List<Long> sequence = new ArrayList<>();
        for (long current = value;; current = current % 2 == 0 ? current / 2 : current * 3 + 1) {
            sequence.add(current);
            if (current == 1) break;
        }
        return challenge(Long.toString(value), sequence.stream().map(String::valueOf)
                .collect(Collectors.joining(" ")) + ";" + sequence.size());
    }

    private static GeneratedChallenge numberBases(SplittableRandom random, boolean includeHex) {
        int value = random.nextInt(10, 10_000);
        String answer = Integer.toBinaryString(value);
        if (includeHex) answer += ";" + Integer.toHexString(value).toUpperCase(Locale.ROOT);
        return challenge(Integer.toString(value), answer);
    }

    private static GeneratedChallenge sortedCsvWords(SplittableRandom random) {
        List<String> values = words(random, random.nextInt(5, 10));
        String payload = String.join(",", values);
        java.util.Collections.sort(values);
        return challenge(payload, String.join(",", values));
    }

    private static GeneratedChallenge binarySum(SplittableRandom random) {
        int first = random.nextInt(1, 512);
        int second = random.nextInt(1, 512);
        return challenge(Integer.toBinaryString(first) + ";" + Integer.toBinaryString(second),
                Integer.toString(first + second));
    }

    private static GeneratedChallenge slidingWindowMaximum(SplittableRandom random) {
        int[] values = randomInts(random, random.nextInt(8, 16), -30, 71);
        int size = random.nextInt(2, Math.min(6, values.length) + 1);
        List<Integer> maxima = new ArrayList<>();
        for (int start = 0; start <= values.length - size; start++) {
            int maximum = values[start];
            for (int index = start + 1; index < start + size; index++) maximum = Math.max(maximum, values[index]);
            maxima.add(maximum);
        }
        return challenge(size + ";" + join(values, ","), maxima.stream().map(String::valueOf)
                .collect(Collectors.joining(",")));
    }

    private static GeneratedChallenge normalizeText(SplittableRandom random) {
        String base = randomWords(random, random.nextInt(3, 7)) + " " + random.nextInt(10, 100);
        String payload = "  " + base.replace(" ", random.nextBoolean() ? ",   " : "!  ") + "  ";
        String answer = payload.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
        return challenge(payload, answer);
    }

    private static GeneratedChallenge sortedCharacters(SplittableRandom random) {
        String payload = randomAlphaNumeric(random, random.nextInt(8, 18));
        char[] values = payload.toCharArray();
        Arrays.sort(values);
        return challenge(payload, new String(values));
    }

    private static GeneratedChallenge reverseBlocks(SplittableRandom random) {
        int[] values = randomInts(random, random.nextInt(7, 16), -20, 60);
        int size = random.nextInt(2, 6);
        int[] answer = values.clone();
        for (int start = 0; start < answer.length; start += size) {
            for (int left = start, right = Math.min(start + size, answer.length) - 1; left < right; left++, right--) {
                int swap = answer[left]; answer[left] = answer[right]; answer[right] = swap;
            }
        }
        return challenge(size + ";" + join(values, ","), join(answer, ","));
    }

    private static GeneratedChallenge wordsByLength(SplittableRandom random) {
        List<String> values = words(random, random.nextInt(5, 10));
        String payload = String.join(" ", values);
        values.sort(Comparator.comparingInt(String::length));
        return challenge(payload, String.join(", ", values));
    }

    private static GeneratedChallenge reverseRunLength(SplittableRandom random) {
        List<String> values = wordsWithRuns(random, random.nextInt(3, 7));
        String payload = String.join(" ", values);
        String answer = values.stream().map(value -> compressSingles(
                        new StringBuilder(value).reverse().toString()))
                .collect(Collectors.joining(" "));
        return challenge(payload, answer);
    }

    private static GeneratedChallenge httpFrames(SplittableRandom random) {
        String path = "/judge?id=" + random.nextInt(1, 1_000);
        String host = word(random, 5, 10) + ".edu";
        String payload = "GET " + path + " HTTP/1.1\r\nHost: " + host + "\r\n\r\n";
        return challenge(splitFrames(payload, 3), "GET;" + path + ";" + host);
    }

    private static GeneratedChallenge formFrames(SplittableRandom random) {
        String name = word(random, 4, 9) + " " + word(random, 4, 9);
        String code = "JNP-" + random.nextInt(1_000, 10_000);
        String payload = "name=" + name.replace(" ", "%20") + "&code=" + code.replace("-", "%2D");
        return challenge(splitFrames(payload, 2), "code=" + code + ";name=" + name);
    }

    private static GeneratedChallenge logFrames(SplittableRandom random) {
        String ip = "10.0." + random.nextInt(0, 256) + "." + random.nextInt(1, 255);
        String path = "/api/" + word(random, 4, 9);
        int status = random.nextBoolean() ? 200 : 404;
        String payload = "ip=" + ip + ";method=GET;path=" + path + ";status=" + status;
        return challenge(splitFrames(payload, 3), "ip=" + ip + ";path=" + path + ";status=" + status);
    }

    private static GeneratedChallenge auditFrames(SplittableRandom random) {
        List<String> rows = new ArrayList<>();
        List<String> ok = new ArrayList<>();
        List<String> fail = new ArrayList<>();
        String[] actions = {"CREATE", "UPDATE", "DELETE", "READ"};
        for (int index = 0; index < random.nextInt(4, 8); index++) {
            String id = "A" + String.format(Locale.ROOT, "%02d", index + 1);
            boolean passed = index % 2 == 0;
            rows.add(id + "," + actions[index % actions.length] + "," + (passed ? "OK" : "FAIL"));
            (passed ? ok : fail).add(id);
        }
        return challenge(splitFrames(String.join("|", rows), 2),
                "OK=" + String.join(",", ok) + ";FAIL=" + String.join(",", fail));
    }

    private static GeneratedChallenge jsonFrames(SplittableRandom random) {
        String event = random.nextBoolean() ? "submit" : "login";
        String user = "B" + random.nextInt(10, 99);
        boolean ok = random.nextBoolean();
        String payload = "{\"event\":\"" + event + "\",\"user\":\"" + user + "\",\"ok\":" + ok + "}";
        return challenge(splitFrames(payload, 2),
                "event=" + event + ";user=" + user + ";ok=" + (ok ? 1 : 0));
    }

    private static GeneratedChallenge crcWords(String payload) {
        String answer = Arrays.stream(payload.split(" ")).map(value -> Long.toUnsignedString(crc(value)))
                .collect(Collectors.joining(","));
        return challenge(payload, answer);
    }

    private static GeneratedChallenge reverseBase64(String payload) {
        String reversed = new StringBuilder(payload).reverse().toString();
        return challenge(payload, reversed + "|" + Base64.getEncoder()
                .encodeToString(reversed.getBytes(StandardCharsets.UTF_8)));
    }

    private static GeneratedChallenge utf8Envelope(String payload) {
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        return challenge(payload, bytes.length + "#" + Long.toUnsignedString(crc(payload)) + "#" + payload);
    }

    private static GeneratedChallenge bigIntegerPair(SplittableRandom random) {
        String firstText = decimalDigits(random, random.nextInt(25, 51));
        String secondText = decimalDigits(random, random.nextInt(20, 41));
        BigInteger first = new BigInteger(firstText);
        BigInteger second = new BigInteger(secondText);
        return challenge(firstText + ";" + secondText,
                first.add(second) + "," + first.subtract(second));
    }

    private static GeneratedChallenge removeCharacters(SplittableRandom random) {
        while (true) {
            String first = randomLetters(random, random.nextInt(10, 21));
            String second = randomLetters(random, random.nextInt(4, 11));
            String answer = first.chars()
                    .filter(value -> second.indexOf(value) < 0)
                    .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                    .toString();
            if (!answer.isEmpty() && answer.length() < first.length()) {
                return challenge(first + ";" + second, answer);
            }
        }
    }

    private static String randomLetters(SplittableRandom random, int length) {
        String alphabet = "abcdefghijklmnopqrstuvwxyz";
        StringBuilder value = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            value.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return value.toString();
    }

    private static String decimalDigits(SplittableRandom random, int length) {
        StringBuilder value = new StringBuilder(length);
        value.append(random.nextInt(1, 10));
        for (int index = 1; index < length; index++) value.append(random.nextInt(10));
        return value.toString();
    }

    private static int[] randomInts(
            SplittableRandom random, int count, int minimum, int maximumExclusive
    ) {
        int[] values = new int[count];
        for (int index = 0; index < count; index++) {
            values[index] = random.nextInt(minimum, maximumExclusive);
        }
        return values;
    }

    private static int[] distinctInts(
            SplittableRandom random, int count, int minimum, int maximumExclusive
    ) {
        TreeSet<Integer> values = new TreeSet<>();
        while (values.size() < count) values.add(random.nextInt(minimum, maximumExclusive));
        int[] result = values.stream().mapToInt(Integer::intValue).toArray();
        for (int index = result.length - 1; index > 0; index--) {
            int swapIndex = random.nextInt(index + 1);
            int swap = result[index]; result[index] = result[swapIndex]; result[swapIndex] = swap;
        }
        return result;
    }

    private static String join(int[] values, String delimiter) {
        return Arrays.stream(values).mapToObj(String::valueOf).collect(Collectors.joining(delimiter));
    }

    private static String word(SplittableRandom random, int minimum, int maximumExclusive) {
        return randomLetters(random, random.nextInt(minimum, maximumExclusive));
    }

    private static List<String> words(SplittableRandom random, int count) {
        List<String> values = new ArrayList<>();
        for (int index = 0; index < count; index++) values.add(word(random, 2, 10));
        return values;
    }

    private static String randomWords(SplittableRandom random, int count) {
        return String.join(" ", words(random, count));
    }

    private static <T> void shuffle(List<T> values, SplittableRandom random) {
        for (int index = values.size() - 1; index > 0; index--) {
            int swapIndex = random.nextInt(index + 1);
            T swap = values.get(index);
            values.set(index, values.get(swapIndex));
            values.set(swapIndex, swap);
        }
    }

    private static LinkedHashMap<Character, Integer> characterCounts(String value) {
        LinkedHashMap<Character, Integer> counts = new LinkedHashMap<>();
        for (char item : value.toCharArray()) counts.merge(item, 1, Integer::sum);
        return counts;
    }

    private static String randomAlphaNumeric(SplittableRandom random, int length) {
        String alphabet = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder value = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            value.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return value.toString();
    }

    private static String caesar(String value, int shift) {
        StringBuilder result = new StringBuilder(value.length());
        for (char item : value.toCharArray()) {
            if (item >= 'a' && item <= 'z') result.append((char) ('a' + (item - 'a' + shift) % 26));
            else if (item >= 'A' && item <= 'Z') result.append((char) ('A' + (item - 'A' + shift) % 26));
            else result.append(item);
        }
        return result.toString();
    }

    private static String titleCase(String value) {
        StringBuilder result = new StringBuilder(value.length());
        boolean nextUpper = true;
        for (char item : value.toCharArray()) {
            result.append(nextUpper ? Character.toUpperCase(item) : item);
            nextUpper = item == ' ';
        }
        return result.toString();
    }

    private static boolean isPrime(int value) {
        if (value < 2) return false;
        for (int divisor = 2; divisor * divisor <= value; divisor++) {
            if (value % divisor == 0) return false;
        }
        return true;
    }

    private static String randomTextWithRuns(SplittableRandom random) {
        StringBuilder value = new StringBuilder();
        char previous = 0;
        for (int group = 0; group < random.nextInt(4, 9); group++) {
            char item;
            do item = (char) ('a' + random.nextInt(8)); while (item == previous);
            previous = item;
            value.append(String.valueOf(item).repeat(random.nextInt(1, 6)));
        }
        return value.toString();
    }

    private static List<String> wordsWithRuns(SplittableRandom random, int count) {
        List<String> values = new ArrayList<>();
        for (int index = 0; index < count; index++) values.add(randomTextWithRuns(random));
        return values;
    }

    private static String compressSingles(String value) {
        StringBuilder answer = new StringBuilder();
        for (int start = 0; start < value.length();) {
            int end = start + 1;
            while (end < value.length() && value.charAt(end) == value.charAt(start)) end++;
            answer.append(value.charAt(start));
            if (end - start > 1) answer.append(end - start);
            start = end;
        }
        return answer.toString();
    }

    private static String splitFrames(String payload, int count) {
        List<String> frames = new ArrayList<>();
        int base = payload.length() / count;
        int start = 0;
        for (int index = 1; index <= count; index++) {
            int end = index == count ? payload.length() : start + base;
            frames.add(payload.substring(start, end));
            start = end;
        }
        return String.join(Q1561Handler.FRAME_SEPARATOR, frames);
    }

    private static String randomUnicodeText(SplittableRandom random) {
        String[] values = {"Lập trình mạng", "Kết nối dữ liệu", "Máy chủ ổn định",
                "Xử lý tiếng Việt", "Giao thức an toàn"};
        return values[random.nextInt(values.length)] + " " + random.nextInt(10, 100);
    }

    private static long crc(String value) {
        CRC32 crc = new CRC32();
        crc.update(value.getBytes(StandardCharsets.UTF_8));
        return crc.getValue();
    }

    private static GeneratedChallenge challenge(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }
}
