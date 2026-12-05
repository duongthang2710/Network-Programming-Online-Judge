package vn.edu.ptit.npoj.application.judge;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.judge.algorithm.CryptoAlgorithms;
import vn.edu.ptit.npoj.application.judge.algorithm.TextAlgorithms;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class ModernRestFoundationQuestionFamily implements QuestionHandlerFamily {
    @Override public String name() { return "modern-rest-foundation"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        return List.of(
                handler("Q2012", ProtocolType.REST_DATA, ModernRestFoundationQuestionFamily::q2012),
                handler("Q2022", ProtocolType.REST_CHARACTER, ModernRestFoundationQuestionFamily::q2022),
                handler("Q2032", ProtocolType.REST_OBJECT, ModernRestFoundationQuestionFamily::q2032),
                handler("Q2071", ProtocolType.REST_METHOD, ModernRestFoundationQuestionFamily::q2071),
                handler("Q2072", ProtocolType.REST_METHOD, ModernRestFoundationQuestionFamily::q2072),
                handler("Q2081", ProtocolType.REST_HEADER, ModernRestFoundationQuestionFamily::q2081),
                hmacHandler(),
                pathMembershipHandler(),
                handler("Q2092", ProtocolType.REST_PATH, ModernRestFoundationQuestionFamily::q2092)
        );
    }

    private static QuestionHandler handler(
            String alias, ProtocolType protocol, LongFunction<GeneratedChallenge> generator
    ) {
        return new DeclarativeQuestionHandler(alias, protocol, generator, AnswerComparators.exactText());
    }

    private static GeneratedChallenge q2012(long seed) {
        var random = new SplittableRandom(seed);
        List<Transaction> values = IntStream.range(0, random.nextInt(6, 13))
                .mapToObj(index -> new Transaction("PAY-" + random.nextInt(100_000, 1_000_000),
                        PhaseFourValues.round2(random.nextDouble(5, 800)),
                        List.of("CAPTURED", "REFUNDED", "FAILED", "PENDING").get(random.nextInt(4))))
                .toList();
        double captured = values.stream().filter(value -> value.status().equals("CAPTURED"))
                .mapToDouble(Transaction::amount).sum();
        double refunded = values.stream().filter(value -> value.status().equals("REFUNDED"))
                .mapToDouble(Transaction::amount).sum();
        long failed = values.stream().filter(value -> value.status().equals("FAILED")).count();
        String json = values.stream().map(value -> "{\"transactionId\":\"" + value.id()
                + "\",\"amount\":" + plain(value.amount())
                + ",\"currency\":\"USD\",\"status\":\"" + value.status() + "\"}")
                .collect(Collectors.joining(",", "[", "]"));
        return challenge("JSON:" + json, plain(captured) + "|" + plain(refunded) + "|"
                + plain(PhaseFourValues.round2(captured - refunded)) + "|" + failed);
    }

    private static GeneratedChallenge q2022(long seed) {
        String payload = logs(new SplittableRandom(seed));
        String answer = java.util.Arrays.stream(payload.split("\\|\\|", -1))
                .map(TextAlgorithms::maskNetworkLabSensitive).collect(Collectors.joining("||"));
        return challenge(payload, answer);
    }

    private static GeneratedChallenge q2032(long seed) {
        var random = new SplittableRandom(seed);
        double weight = PhaseFourValues.round2(random.nextDouble(1, 20));
        int maxEta = random.nextInt(2, 7);
        List<Quote> quotes = List.of(
                quote(random, "DHL", maxEta), quote(random, "GHN", maxEta),
                quote(random, "UPS", maxEta));
        Quote selected = quotes.stream().filter(value -> value.eta() <= maxEta)
                .min(Comparator.comparingDouble((Quote value) -> value.total(weight))
                        .thenComparing(Quote::reliability, Comparator.reverseOrder())).orElseThrow();
        String json = "{\"orderId\":\"ORD-" + random.nextInt(10_000, 100_000)
                + "\",\"weightKg\":" + plain(weight) + ",\"maxEtaDays\":" + maxEta
                + ",\"quotes\":" + quotes.stream().map(Quote::json)
                .collect(Collectors.joining(",", "[", "]")) + "}";
        return challenge(json, selected.carrier() + "|" + plain(selected.total(weight))
                + "|" + selected.eta());
    }

    private static GeneratedChallenge q2071(long seed) {
        var random = new SplittableRandom(seed);
        String payload = "{\"accountId\":\"ACC-" + random.nextInt(10_000, 100_000)
                + "\",\"currentStatus\":\"PENDING_ACTIVATION\",\"riskLevel\":"
                + random.nextInt(1, 6) + ",\"requiresAudit\":" + random.nextBoolean() + "}";
        return challenge(payload, "ACTIVE|SELF");
    }

    private static GeneratedChallenge q2072(long seed) {
        var random = new SplittableRandom(seed);
        String etag = "W/\"ticket-" + token(random, 8) + "\"";
        String payload = "{\"ticketId\":\"TCK-" + random.nextInt(10_000, 100_000)
                + "\",\"status\":\"IN_REVIEW\",\"targetStatus\":\"RESOLVED\",\"version\":"
                + random.nextInt(1, 8) + ",\"etag\":\"" + etag.replace("\"", "\\\"") + "\"}";
        return challenge(payload, "RESOLVED|" + etag);
    }

    private static GeneratedChallenge q2081(long seed) {
        var random = new SplittableRandom(seed);
        List<String> ids = IntStream.range(0, random.nextInt(5, 10))
                .mapToObj(index -> "TRX-" + random.nextInt(100_000, 1_000_000)).toList();
        String checksum = CryptoAlgorithms.sha256Hex(String.join("|", ids));
        String json = ids.stream().map(value -> "\"" + value + "\"")
                .collect(Collectors.joining(",", "[", "]"));
        return challenge("HEADER_REPLAY:" + checksum + Q2051Handler.SEPARATOR + json, checksum);
    }

    private static QuestionHandler hmacHandler() {
        return new DeclarativeQuestionHandler("Q2082", ProtocolType.REST_HEADER,
                ModernRestFoundationQuestionFamily::q2082, (expected, submitted) -> {
                    if (submitted == null || !submitted.matches("[0-9a-f]{64}\\|[A-Z0-9]{6,32}")) {
                        return Verdict.FORMAT_ERROR;
                    }
                    String[] expectedFields = expected.split("\\|", 3);
                    int split = submitted.indexOf('|');
                    String signature = submitted.substring(0, split);
                    String student = submitted.substring(split + 1);
                    String payload = expectedFields[1] + ":" + expectedFields[2] + ":" + student;
                    return CryptoAlgorithms.hmacSha256Hex(expectedFields[0], payload).equals(signature)
                            ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
                });
    }

    private static QuestionHandler pathMembershipHandler() {
        return new DeclarativeQuestionHandler("Q2091", ProtocolType.REST_PATH,
                ModernRestFoundationQuestionFamily::q2091, (expected, submitted) -> {
                    if (submitted == null || !submitted.matches("\\d+\\|USD")) {
                        return Verdict.FORMAT_ERROR;
                    }
                    int separator = expected.indexOf('|');
                    String id = submitted.substring(0, submitted.indexOf('|'));
                    boolean allowed = List.of(expected.substring(0, separator).split(","))
                            .contains(id);
                    return allowed ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
                });
    }

    private static GeneratedChallenge q2082(long seed) {
        var random = new SplittableRandom(seed);
        String nonce = token(random, 12);
        String key = "key-" + token(random, 10);
        List<String> events = IntStream.range(0, 5)
                .mapToObj(index -> "EVT-" + random.nextInt(100_000, 1_000_000)).toList();
        String joined = String.join("|", events);
        String json = "{\"nonce\":\"" + nonce + "\",\"events\":" + events.stream()
                .map(value -> "\"" + value + "\"").collect(Collectors.joining(",", "[", "]"))
                + ",\"signingKey\":\"" + key + "\"}";
        return challenge("HEADER_SIGNATURE:" + json, key + "|" + nonce + "|" + joined);
    }

    private static GeneratedChallenge q2091(long seed) {
        var random = new SplittableRandom(seed);
        String json = IntStream.rangeClosed(1, 4).mapToObj(id -> "{\"id\":" + id
                + ",\"customer\":\"CUS-" + random.nextInt(100, 1_000)
                + "\",\"totalVND\":" + random.nextInt(1_000_000, 9_000_000) + "}")
                .collect(Collectors.joining(",", "[", "]"));
        return challenge(json, "1,2,3,4|USD");
    }

    private static GeneratedChallenge q2092(long seed) {
        var random = new SplittableRandom(seed);
        List<Customer> values = IntStream.range(0, 7).mapToObj(index -> new Customer(
                "CUS-" + random.nextInt(1_000, 10_000), index % 3 == 0 ? "OVERDUE" : "CURRENT",
                random.nextInt(1, 6), random.nextInt(100, 10_001))).toList();
        Customer selected = values.stream().filter(value -> value.status().equals("OVERDUE"))
                .max(Comparator.comparingInt(Customer::amount)).orElseThrow();
        String json = values.stream().map(Customer::json)
                .collect(Collectors.joining(",", "[", "]"));
        return challenge(json, selected.id() + "|OVERDUE|" + selected.page());
    }

    private static Quote quote(SplittableRandom random, String carrier, int maxEta) {
        return new Quote(carrier, PhaseFourValues.round2(random.nextDouble(3, 15)),
                PhaseFourValues.round2(random.nextDouble(.5, 3)), random.nextInt(1, maxEta + 1),
                PhaseFourValues.round2(random.nextDouble(.8, 1)));
    }

    private static String logs(SplittableRandom random) {
        return IntStream.range(0, 5).mapToObj(index -> List.of("INFO", "WARN", "ERROR")
                .get(random.nextInt(3)) + " user=u" + index + "@ptit.edu.vn phone=0"
                + random.nextInt(100_000_000, 1_000_000_000) + " token=" + token(random, 10)
                + " action=checkout-" + random.nextInt(100)).collect(Collectors.joining("||"));
    }

    private static String token(SplittableRandom random, int length) {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        return IntStream.range(0, length)
                .mapToObj(index -> Character.toString(alphabet.charAt(random.nextInt(alphabet.length()))))
                .collect(Collectors.joining());
    }

    private static String plain(double value) {
        return BigDecimal.valueOf(PhaseFourValues.round2(value)).stripTrailingZeros().toPlainString();
    }

    private static GeneratedChallenge challenge(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }

    private record Transaction(String id, double amount, String status) { }
    private record Quote(String carrier, double base, double perKg, int eta, double reliability) {
        double total(double weight) { return PhaseFourValues.round2(base + weight * perKg); }
        String json() { return String.format(Locale.ROOT,
                "{\"carrier\":\"%s\",\"baseFee\":%s,\"perKgFee\":%s,\"etaDays\":%d,\"reliability\":%s}",
                carrier, plain(base), plain(perKg), eta, plain(reliability)); }
    }
    private record Customer(String id, String status, int page, int amount) {
        String json() { return "{\"customerId\":\"" + id + "\",\"status\":\"" + status
                + "\",\"overdueAmount\":" + amount + ",\"page\":" + page + "}"; }
    }
}
