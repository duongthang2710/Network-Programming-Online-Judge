package vn.edu.ptit.npoj.application.judge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.ObjectPayloads;
import vn.edu.ptit.npoj.transport.tcp.TcpDataServer;

@Component
public class ModernSocketQuestionFamily implements QuestionHandlerFamily {
    private static final List<String> CATEGORIES = List.of("BOOK", "GAME", "FOOD", "TECH");
    private static final List<String> REGIONS = List.of("north", "south", "east", "west");

    @Override public String name() { return "modern-socket"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        return List.of(
                handler("Q1811", ProtocolType.TCP_BYTE_RAW, ModernSocketQuestionFamily::q1811),
                handler("Q1812", ProtocolType.TCP_BYTE_RAW, ModernSocketQuestionFamily::q1812),
                handler("Q1821", ProtocolType.TCP_DATA, ModernSocketQuestionFamily::q1821),
                handler("Q1822", ProtocolType.TCP_DATA, ModernSocketQuestionFamily::q1822),
                handler("Q1831", ProtocolType.TCP_CHARACTER, ModernSocketQuestionFamily::q1831),
                handler("Q1832", ProtocolType.TCP_CHARACTER, ModernSocketQuestionFamily::q1832),
                handler("Q1542", ProtocolType.TCP_OBJECT, ModernSocketQuestionFamily::q1542),
                handler("Q1841", ProtocolType.TCP_OBJECT, ModernSocketQuestionFamily::q1841),
                handler("Q1842", ProtocolType.TCP_OBJECT, ModernSocketQuestionFamily::q1842),
                handler("Q1851", ProtocolType.TCP_GZIP, ModernSocketQuestionFamily::q1851),
                handler("Q1852", ProtocolType.TCP_GZIP, ModernSocketQuestionFamily::q1852),
                handler("Q1861", ProtocolType.TCP_NIO, ModernSocketQuestionFamily::q1861),
                handler("Q1862", ProtocolType.TCP_NIO, ModernSocketQuestionFamily::q1862),
                handler("Q1871", ProtocolType.UDP_DATA, ModernSocketQuestionFamily::q1871),
                handler("Q1872", ProtocolType.UDP_DATA, ModernSocketQuestionFamily::q1872),
                handler("Q1881", ProtocolType.UDP_STRING, ModernSocketQuestionFamily::q1881),
                handler("Q1882", ProtocolType.UDP_STRING, ModernSocketQuestionFamily::q1882),
                handler("Q1632", ProtocolType.UDP_OBJECT, ModernSocketQuestionFamily::q1632),
                handler("Q1891", ProtocolType.UDP_OBJECT, ModernSocketQuestionFamily::q1891),
                handler("Q1892", ProtocolType.UDP_OBJECT, ModernSocketQuestionFamily::q1892)
        );
    }

    private static QuestionHandler handler(
            String alias, ProtocolType protocol, LongFunction<GeneratedChallenge> generator
    ) {
        return new DeclarativeQuestionHandler(
                alias, protocol, generator, AnswerComparators.exactText());
    }

    private static GeneratedChallenge q1811(long seed) {
        var random = new SplittableRandom(seed);
        int[] values = IntStream.range(0, random.nextInt(8, 21))
                .map(ignored -> random.nextInt(0, 256)).toArray();
        return challenge(csv(values), ModernSocketAlgorithms.primePositionChecksum(values));
    }

    private static GeneratedChallenge q1812(long seed) {
        var random = new SplittableRandom(seed);
        List<String> packets = new ArrayList<>();
        for (int packet = 0; packet < random.nextInt(4, 9); packet++) {
            int[] bytes = IntStream.range(0, random.nextInt(2, 7))
                    .map(ignored -> random.nextInt(0, 256)).toArray();
            int checksum = Arrays.stream(bytes).sum() & 0xff;
            if (packet % 3 == 1) checksum = (checksum + random.nextInt(1, 255)) & 0xff;
            String value = IntStream.concat(Arrays.stream(bytes), IntStream.of(checksum))
                    .mapToObj(number -> String.format(Locale.ROOT, "%02X", number))
                    .collect(Collectors.joining("-"));
            packets.add(value);
        }
        String payload = String.join("|", packets);
        return challenge(payload, ModernSocketAlgorithms.validHexPackets(payload));
    }

    private static GeneratedChallenge q1821(long seed) {
        var random = new SplittableRandom(seed);
        List<ModernSocketAlgorithms.RevenueRecord> records = IntStream
                .range(0, random.nextInt(6, 15))
                .mapToObj(index -> new ModernSocketAlgorithms.RevenueRecord(
                        CATEGORIES.get(random.nextInt(CATEGORIES.size())),
                        PhaseFourValues.round2(random.nextDouble(10, 500)), random.nextInt(1, 9)))
                .toList();
        String payload = TcpDataServer.RECORD_PAYLOAD_PREFIX + records.stream()
                .map(value -> value.category() + "," + ModernSocketAlgorithms.decimal(value.amount())
                        + "," + value.quantity()).collect(Collectors.joining("|"));
        return challenge(payload, ModernSocketAlgorithms.revenue(records));
    }

    private static GeneratedChallenge q1822(long seed) {
        var random = new SplittableRandom(seed);
        double[] values = IntStream.range(0, random.nextInt(8, 18))
                .mapToDouble(index -> PhaseFourValues.round2(random.nextDouble(5, 180))).toArray();
        String data = Arrays.stream(values).mapToObj(ModernSocketAlgorithms::decimal)
                .collect(Collectors.joining(","));
        return challenge(TcpDataServer.DOUBLE_PAYLOAD_PREFIX + data,
                ModernSocketAlgorithms.latency(values));
    }

    private static GeneratedChallenge q1831(long seed) {
        var random = new SplittableRandom(seed);
        String payload = IntStream.range(0, random.nextInt(5, 11)).mapToObj(index ->
                "U" + (300 + index) + " action=" + (index % 2 == 0 ? "PAY" : "REFUND")
                        + " risk=" + random.nextInt(5, 96) + " amount="
                        + ModernSocketAlgorithms.decimal(random.nextDouble(100, 9_000)))
                .collect(Collectors.joining("||"));
        return challenge(payload, ModernSocketAlgorithms.riskyTransactions(payload));
    }

    private static GeneratedChallenge q1832(long seed) {
        String payload = sentence(new SplittableRandom(seed), 14);
        return challenge(payload, ModernSocketAlgorithms.topBigrams(payload));
    }

    private static GeneratedChallenge q1542(long seed) {
        var random = new SplittableRandom(seed);
        int id = random.nextInt(1_000, 10_000);
        String code = "sv" + Integer.toString(random.nextInt(10_000), 36);
        double gpa = PhaseFourValues.round2(random.nextDouble(1, 4));
        String letter = gpa >= 3.6 ? "A" : gpa >= 3.2 ? "B" : gpa >= 2.5 ? "C"
                : gpa >= 2.0 ? "D" : "F";
        String payload = ObjectPayloads.STUDENT + id + "|" + PhaseFourValues.encode(code)
                + "|" + ModernSocketAlgorithms.decimal(gpa) + "|";
        String answer = id + "|" + PhaseFourValues.encode(code.toUpperCase(Locale.ROOT))
                + "|" + ModernSocketAlgorithms.decimal(gpa) + "|" + letter;
        return challenge(payload, answer);
    }

    private static GeneratedChallenge q1841(long seed) {
        var random = new SplittableRandom(seed);
        int id = random.nextInt(1_000, 10_000);
        String name = "Product " + Integer.toString(random.nextInt(1_000), 36);
        double price = PhaseFourValues.round2(random.nextDouble(100, 1_500));
        int discount = random.nextInt(0, 31);
        double result = PhaseFourValues.round2(price * (100 - discount) / 100 * 1.08
                + (price >= 800 ? 15 : 0));
        String prefix = id + "|" + PhaseFourValues.encode(name) + "|";
        return challenge(prefix + ModernSocketAlgorithms.decimal(price) + "|" + discount,
                prefix + ModernSocketAlgorithms.decimal(result) + "|" + discount);
    }

    private static GeneratedChallenge q1842(long seed) {
        var random = new SplittableRandom(seed);
        int id = random.nextInt(1_000, 10_000);
        String code = "sv-" + Integer.toString(random.nextInt(10_000), 36) + "-24";
        String normalized = code.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        double gpa = PhaseFourValues.round2(random.nextDouble(1, 4));
        String letter = gpa >= 3.7 ? "A" : gpa >= 3.4 ? "B+" : gpa >= 3.0 ? "B"
                : gpa >= 2.5 ? "C+" : gpa >= 2.0 ? "C" : "F";
        String payload = ObjectPayloads.STUDENT + id + "|" + PhaseFourValues.encode(code)
                + "|" + ModernSocketAlgorithms.decimal(gpa) + "|";
        String answer = id + "|" + PhaseFourValues.encode(normalized) + "|"
                + ModernSocketAlgorithms.decimal(gpa) + "|" + letter;
        return challenge(payload, answer);
    }

    private static GeneratedChallenge q1851(long seed) {
        var random = new SplittableRandom(seed);
        String payload = IntStream.range(0, random.nextInt(6, 15)).mapToObj(index ->
                REGIONS.get(random.nextInt(REGIONS.size())) + ","
                        + (random.nextInt(4) == 0 ? "FAILED" : "PAID") + ","
                        + ModernSocketAlgorithms.decimal(random.nextDouble(10, 800)))
                .collect(Collectors.joining("|"));
        return challenge(payload, ModernSocketAlgorithms.paidRevenue(payload));
    }

    private static GeneratedChallenge q1852(long seed) {
        String payload = logs(new SplittableRandom(seed), 7);
        return challenge(payload, ModernSocketAlgorithms.maskAndSortLogs(payload));
    }

    private static GeneratedChallenge q1861(long seed) {
        var random = new SplittableRandom(seed);
        String payload = IntStream.range(0, random.nextInt(5, 10)).mapToObj(index ->
                "I" + (400 + index) + ":" + random.nextInt(1, 9) + ":"
                        + ModernSocketAlgorithms.decimal(random.nextDouble(20, 300)))
                .collect(Collectors.joining("|"));
        return challenge(frames(payload, 3), ModernSocketAlgorithms.invoices(payload));
    }

    private static GeneratedChallenge q1862(long seed) {
        var random = new SplittableRandom(seed);
        String payload = IntStream.range(0, random.nextInt(6, 12)).mapToObj(index ->
                "R" + (500 + index) + "," + (index % 2 == 0 ? "AUTH" : "PAY")
                        + "," + random.nextInt(20, 101)).collect(Collectors.joining("|"));
        return challenge(frames(payload, 2), ModernSocketAlgorithms.classifyScores(payload));
    }

    private static GeneratedChallenge q1871(long seed) {
        int[] values = integers(new SplittableRandom(seed), 8, 18, -100, 501);
        return challenge(csv(values), ModernSocketAlgorithms.percentileAndAboveAverage(values));
    }

    private static GeneratedChallenge q1872(long seed) {
        int[] values = integers(new SplittableRandom(seed), 10, 20, -30, 101);
        return challenge(csv(values), ModernSocketAlgorithms.longestIncreasingSegment(values));
    }

    private static GeneratedChallenge q1881(long seed) {
        var random = new SplittableRandom(seed);
        String payload = "user=user" + random.nextInt(100) + "&role=risk%20team&zone="
                + (random.nextBoolean() ? "south%2Deast" : "north");
        return challenge(payload, ModernSocketAlgorithms.normalizeQuery(payload));
    }

    private static GeneratedChallenge q1882(long seed) {
        String payload = logs(new SplittableRandom(seed), 6);
        return challenge(payload, ModernSocketAlgorithms.maskedLogStats(payload));
    }

    private static GeneratedChallenge q1632(long seed) {
        return pricedProduct(seed, false);
    }

    private static GeneratedChallenge q1891(long seed) {
        var random = new SplittableRandom(seed);
        String id = "EMP" + random.nextInt(100, 1_000);
        String name = List.of("le THI an", "nGUYEN van binh", "tran MINH chau")
                .get(random.nextInt(3));
        double salary = PhaseFourValues.round2(random.nextDouble(8_000, 30_000));
        String date = random.nextInt(2018, 2026) + "-0" + random.nextInt(1, 10)
                + "-" + String.format(Locale.ROOT, "%02d", random.nextInt(1, 28));
        String payload = id + "|" + PhaseFourValues.encode(name) + "|"
                + ModernSocketAlgorithms.decimal(salary) + "|" + date;
        return challenge(payload, ModernSocketAlgorithms.normalizeEmployee(id, name, salary, date));
    }

    private static GeneratedChallenge q1892(long seed) {
        return pricedProduct(seed, true);
    }

    private static GeneratedChallenge pricedProduct(long seed, boolean feeProfile) {
        var random = new SplittableRandom(seed);
        String id = "P" + random.nextInt(1_000, 10_000);
        String name = "SKU-" + Integer.toString(random.nextInt(100_000), 36);
        double base = PhaseFourValues.round2(random.nextDouble(100, 1_500));
        double tax = random.nextInt(0, 21);
        double discount = random.nextInt(0, 31);
        double result = PhaseFourValues.round2(base * (1 + tax / 100)
                * (1 - discount / 100) + (feeProfile && base >= 1_000 ? 25 : 0));
        String common = id + "|" + PhaseFourValues.encode(name) + "|"
                + ModernSocketAlgorithms.decimal(base) + "|" + ModernSocketAlgorithms.decimal(tax)
                + "|" + ModernSocketAlgorithms.decimal(discount) + "|";
        return challenge(ObjectPayloads.PRICED_PRODUCT + common + "0.00",
                common + ModernSocketAlgorithms.decimal(result));
    }

    private static String sentence(SplittableRandom random, int length) {
        List<String> words = List.of("payment", "ticket", "refund", "account", "customer");
        return IntStream.range(0, length).mapToObj(index -> words.get(random.nextInt(words.size())))
                .collect(Collectors.joining(" ")) + ".";
    }

    private static String logs(SplittableRandom random, int count) {
        List<String> levels = List.of("INFO", "WARN", "ERROR");
        return IntStream.range(0, count).mapToObj(index -> levels.get(random.nextInt(levels.size()))
                + " user=u" + index + " email=u" + index + "@example.com phone=0"
                + random.nextInt(100_000_000, 1_000_000_000) + " token="
                + Integer.toString(random.nextInt(), 36).replace("-", "x"))
                .collect(Collectors.joining("||"));
    }

    private static String frames(String payload, int count) {
        int base = payload.length() / count;
        List<String> parts = new ArrayList<>();
        int start = 0;
        for (int index = 1; index <= count; index++) {
            int end = index == count ? payload.length() : start + base;
            parts.add(payload.substring(start, end));
            start = end;
        }
        return String.join(Q1561Handler.FRAME_SEPARATOR, parts);
    }

    private static int[] integers(
            SplittableRandom random, int minLength, int maxLength, int origin, int bound
    ) {
        return IntStream.range(0, random.nextInt(minLength, maxLength + 1))
                .map(index -> random.nextInt(origin, bound)).toArray();
    }

    private static String csv(int[] values) {
        return Arrays.stream(values).mapToObj(Integer::toString).collect(Collectors.joining(","));
    }

    private static GeneratedChallenge challenge(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }
}
