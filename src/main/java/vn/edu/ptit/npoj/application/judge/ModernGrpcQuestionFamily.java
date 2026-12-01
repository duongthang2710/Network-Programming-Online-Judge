package vn.edu.ptit.npoj.application.judge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.judge.algorithm.NumericAlgorithms;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class ModernGrpcQuestionFamily implements QuestionHandlerFamily {
    @Override public String name() { return "modern-grpc"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        return List.of(
                handler("Q2112", ProtocolType.GRPC_DATA, ModernGrpcQuestionFamily::q2112),
                handler("Q2113", ProtocolType.GRPC_DATA, ModernGrpcQuestionFamily::q2113),
                handler("Q2122", ProtocolType.GRPC_CHARACTER, ModernGrpcQuestionFamily::q2122),
                handler("Q2123", ProtocolType.GRPC_CHARACTER, ModernGrpcQuestionFamily::q2123),
                handler("Q2132", ProtocolType.GRPC_OBJECT, ModernGrpcQuestionFamily::q2132)
        );
    }

    private static QuestionHandler handler(
            String alias, ProtocolType protocol, LongFunction<GeneratedChallenge> generator
    ) {
        return new DeclarativeQuestionHandler(alias, protocol, generator, AnswerComparators.exactText());
    }

    private static GeneratedChallenge q2112(long seed) {
        var random = new SplittableRandom(seed);
        List<Transaction> transactions = IntStream.range(0, random.nextInt(7, 13)).mapToObj(index -> new Transaction(
                "TXR-" + random.nextInt(100_000, 1_000_000), PhaseFourValues.round2(random.nextDouble(100, 9_000)),
                List.of("VN", "SG", "BR", "US").get(random.nextInt(4)), random.nextInt(0, 4), random.nextBoolean())).toList();
        List<Transaction> risky = transactions.stream().filter(Transaction::requiresReview).toList();
        double total = PhaseFourValues.round2(risky.stream().mapToDouble(Transaction::amount).sum());
        String payload = "{\"transactions\":" + transactions.stream().map(Transaction::json)
                .collect(Collectors.joining(",", "[", "]")) + "}";
        String answer = risky.stream().map(Transaction::id).collect(Collectors.joining(","))
                + "|" + risky.size() + "|" + PhaseFourValues.decimal(total);
        return new GeneratedChallenge(payload, answer);
    }

    private static GeneratedChallenge q2113(long seed) {
        var random = new SplittableRandom(seed);
        double threshold = PhaseFourValues.round2(random.nextDouble(55, 95));
        List<Reading> readings = IntStream.range(0, random.nextInt(8, 16)).mapToObj(index -> new Reading(
                "SNS-" + random.nextInt(10, 100), 1_700_000_000L + index * 60L,
                PhaseFourValues.round2(random.nextDouble(20, 120)))).toList();
        double average = PhaseFourValues.round2(readings.stream().mapToDouble(Reading::value).average().orElseThrow());
        int[] hundredths = readings.stream().mapToInt(value -> (int) Math.round(value.value() * 100)).toArray();
        double p95 = NumericAlgorithms.nearestRankPercentile(hundredths, 95) / 100.0;
        long anomalies = readings.stream().filter(value -> value.value() > threshold).count();
        String payload = "{\"threshold\":" + decimal(threshold) + ",\"readings\":" + readings.stream()
                .map(Reading::json).collect(Collectors.joining(",", "[", "]")) + "}";
        return new GeneratedChallenge(payload, PhaseFourValues.decimal(average) + "|"
                + PhaseFourValues.decimal(p95) + "|" + anomalies);
    }

    private static GeneratedChallenge q2122(long seed) {
        var random = new SplittableRandom(seed);
        List<String> tags = List.of("account", "payment", "refund", "shipping");
        List<String> entries = IntStream.range(0, 12).mapToObj(index -> {
            String tag = tags.get(random.nextInt(tags.size()));
            return "TCK-" + random.nextInt(1000, 9999) + " "
                    + (random.nextBoolean() ? tag : tag.toUpperCase(Locale.ROOT)) + " issue from customer";
        }).toList();
        Map<String, Long> counts = tags.stream().collect(Collectors.toMap(tag -> tag,
                tag -> entries.stream().filter(value -> value.toLowerCase(Locale.ROOT).contains(tag)).count()));
        List<String> values = tags.stream().filter(tag -> counts.get(tag) > 0).sorted().toList();
        return textChallenge("ticket_tags", entries, values, counts);
    }

    private static GeneratedChallenge q2123(long seed) {
        var random = new SplittableRandom(seed);
        List<String> levels = List.of("INFO", "WARN", "ERROR");
        List<String> entries = new ArrayList<>();
        for (int index = 0; index < 12; index++) {
            String level = levels.get(random.nextInt(levels.size()));
            String code = level.equals("ERROR") ? " code=E" + random.nextInt(100, 1000) : "";
            entries.add(level + " service=checkout" + code + " message=event" + index);
        }
        if (entries.stream().noneMatch(value -> value.startsWith("ERROR"))) {
            entries.set(entries.size() - 1, "ERROR service=checkout code=E500 message=forced");
        }
        Map<String, Long> counts = entries.stream().collect(Collectors.groupingBy(
                value -> value.substring(0, value.indexOf(' ')), Collectors.counting()));
        String firstCode = entries.stream().filter(value -> value.contains("code="))
                .map(value -> value.substring(value.indexOf("code=") + 5).split(" ", 2)[0]).findFirst().orElseThrow();
        return textChallenge("severity_counts", entries, List.of(firstCode), counts);
    }

    private static GeneratedChallenge q2132(long seed) {
        var random = new SplittableRandom(seed);
        double weight = PhaseFourValues.round2(random.nextDouble(1, 20));
        int maxEta = random.nextInt(2, 7);
        List<Quote> quotes = IntStream.range(0, 4).mapToObj(index -> new Quote(
                List.of("DHL", "GHN", "UPS", "VNPOST").get(index),
                PhaseFourValues.round2(random.nextDouble(3, 15)), PhaseFourValues.round2(random.nextDouble(.5, 3)),
                random.nextInt(1, maxEta + 1), PhaseFourValues.round2(random.nextDouble(.8, 1)))).toList();
        Quote selected = quotes.stream().min(Comparator.comparingDouble((Quote value) -> value.total(weight))
                .thenComparing(Quote::reliability, Comparator.reverseOrder())).orElseThrow();
        String payload = "{\"orderId\":\"ORD-" + random.nextInt(10_000, 100_000) + "\",\"weightKg\":"
                + decimal(weight) + ",\"maxEtaDays\":" + maxEta + ",\"quotes\":" + quotes.stream()
                .map(Quote::json).collect(Collectors.joining(",", "[", "]")) + "}";
        return new GeneratedChallenge(payload, selected.carrier() + "|"
                + PhaseFourValues.decimal(selected.total(weight)) + "|" + selected.eta());
    }

    private static GeneratedChallenge textChallenge(
            String mode, List<String> entries, List<String> values, Map<String, Long> counts
    ) {
        String payload = "{\"mode\":\"" + mode + "\",\"entries\":" + strings(entries) + "}";
        String canonicalCounts = counts.entrySet().stream().filter(entry -> entry.getValue() > 0)
                .sorted(Map.Entry.comparingByKey()).map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(","));
        return new GeneratedChallenge(payload, String.join(",", values) + "|" + canonicalCounts);
    }

    private static String strings(List<String> values) {
        return values.stream().map(value -> "\"" + value + "\"").collect(Collectors.joining(",", "[", "]"));
    }
    private static String decimal(double value) { return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString(); }

    private record Transaction(String id, double amount, String country, int chargebacks, boolean newDevice) {
        boolean requiresReview() { return amount >= 5_000 || chargebacks >= 2 || (newDevice && !country.equals("VN")); }
        String json() { return "{\"transactionId\":\"" + id + "\",\"amount\":" + decimal(amount)
                + ",\"currency\":\"USD\",\"country\":\"" + country + "\",\"chargebackCount\":"
                + chargebacks + ",\"newDevice\":" + newDevice + "}"; }
    }
    private record Reading(String sensorId, long timestamp, double value) {
        String json() { return "{\"sensorId\":\"" + sensorId + "\",\"timestamp\":" + timestamp
                + ",\"value\":" + decimal(value) + "}"; }
    }
    private record Quote(String carrier, double base, double perKg, int eta, double reliability) {
        double total(double weight) { return PhaseFourValues.round2(base + weight * perKg); }
        String json() { return "{\"carrier\":\"" + carrier + "\",\"baseFee\":" + decimal(base)
                + ",\"perKgFee\":" + decimal(perKg) + ",\"etaDays\":" + eta
                + ",\"reliability\":" + decimal(reliability) + "}"; }
    }
}
