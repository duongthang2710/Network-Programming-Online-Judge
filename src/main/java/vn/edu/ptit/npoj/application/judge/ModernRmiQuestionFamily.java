package vn.edu.ptit.npoj.application.judge;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.judge.algorithm.NumericAlgorithms;
import vn.edu.ptit.npoj.application.judge.algorithm.TextAlgorithms;
import vn.edu.ptit.npoj.domain.judge.AnswerComparators;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class ModernRmiQuestionFamily implements QuestionHandlerFamily {
    private static final List<String> PRIORITIES =
            List.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    @Override public String name() { return "modern-rmi"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        return List.of(
                handler("Q1721", ProtocolType.RMI_DATA, ModernRmiQuestionFamily::q1721),
                handler("Q1722", ProtocolType.RMI_DATA, ModernRmiQuestionFamily::q1722),
                handler("Q1731", ProtocolType.RMI_CHARACTER, ModernRmiQuestionFamily::q1731),
                handler("Q1732", ProtocolType.RMI_CHARACTER, ModernRmiQuestionFamily::q1732),
                handler("Q1741", ProtocolType.RMI_OBJECT, seed -> ticket(seed, false)),
                handler("Q1742", ProtocolType.RMI_OBJECT, seed -> order(seed, false)),
                handler("Q1911", ProtocolType.RMI_BYTE, ModernRmiQuestionFamily::q1911),
                handler("Q1912", ProtocolType.RMI_BYTE, ModernRmiQuestionFamily::q1912),
                handler("Q1921", ProtocolType.RMI_DATA, ModernRmiQuestionFamily::q1921),
                handler("Q1922", ProtocolType.RMI_DATA, ModernRmiQuestionFamily::q1922),
                handler("Q1931", ProtocolType.RMI_CHARACTER, ModernRmiQuestionFamily::q1931),
                handler("Q1932", ProtocolType.RMI_CHARACTER, ModernRmiQuestionFamily::q1932),
                handler("Q1941", ProtocolType.RMI_OBJECT, seed -> ticket(seed, true)),
                handler("Q1942", ProtocolType.RMI_OBJECT, seed -> order(seed, true))
        );
    }

    private static QuestionHandler handler(
            String alias, ProtocolType protocol, LongFunction<GeneratedChallenge> generator
    ) {
        return new DeclarativeQuestionHandler(
                alias, protocol, generator, AnswerComparators.exactText());
    }

    private static GeneratedChallenge q1721(long seed) {
        var random = new SplittableRandom(seed);
        int start = random.nextInt(2, 150);
        int end = start + random.nextInt(20, 80);
        String answer = IntStream.rangeClosed(start, end).filter(NumericAlgorithms::isPrime)
                .mapToObj(Integer::toString).collect(Collectors.joining(",", "[", "]"));
        return challenge("STRING:" + start + ";" + end, answer);
    }

    private static GeneratedChallenge q1722(long seed) {
        double[] values = doubles(new SplittableRandom(seed));
        double average = Arrays.stream(values).average().orElseThrow();
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        int p95Index = (int) Math.ceil(sorted.length * .95) - 1;
        long above = Arrays.stream(values).filter(value -> value > average).count();
        String data = Arrays.stream(values).mapToObj(ModernSocketAlgorithms::decimal)
                .collect(Collectors.joining(","));
        String answer = ModernSocketAlgorithms.decimal(average) + ";"
                + ModernSocketAlgorithms.decimal(sorted[p95Index]) + ";" + above;
        return challenge("STRING:" + data, answer);
    }

    private static GeneratedChallenge q1731(long seed) {
        String payload = sentence(new SplittableRandom(seed));
        return challenge(payload, TextAlgorithms.normalizeWords(payload));
    }

    private static GeneratedChallenge q1732(long seed) {
        String payload = logLevels(new SplittableRandom(seed), false);
        return challenge(payload, logCounts(payload, false));
    }

    private static GeneratedChallenge q1911(long seed) {
        int[] values = bytes(new SplittableRandom(seed));
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (int value : values) counts.merge(value, 1, Integer::sum);
        String answer = counts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(3).map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("|"));
        return challenge(csv(values), answer);
    }

    private static GeneratedChallenge q1912(long seed) {
        int[] values = bytes(new SplittableRandom(seed));
        int checksum = 0;
        int even = 0;
        for (int value : values) {
            checksum = (checksum * 31 + value) % 100_000;
            if (value % 2 == 0) even++;
        }
        return challenge(csv(values), "checksum=" + checksum + ";evenBytes=" + even);
    }

    private static GeneratedChallenge q1921(long seed) {
        int[] values = IntStream.range(0, new SplittableRandom(seed).nextInt(7, 16))
                .map(index -> new SplittableRandom(seed + index * 31).nextInt(0, 101)).toArray();
        List<Integer> peaks = IntStream.range(0, values.length)
                .filter(index -> (index == 0 || values[index] > values[index - 1])
                        && (index == values.length - 1 || values[index] > values[index + 1]))
                .map(index -> index + 1).boxed().toList();
        return challenge("INT_ARRAY:" + csv(values), peaks.stream()
                .map(Object::toString).collect(Collectors.joining(",", "[", "]")));
    }

    private static GeneratedChallenge q1922(long seed) {
        double[] values = doubles(new SplittableRandom(seed));
        double average = Arrays.stream(values).average().orElseThrow();
        double stddev = Math.sqrt(Arrays.stream(values)
                .map(value -> (value - average) * (value - average)).sum() / values.length);
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        double p95 = sorted[(int) Math.ceil(values.length * .95) - 1];
        String data = Arrays.stream(values).mapToObj(ModernSocketAlgorithms::decimal)
                .collect(Collectors.joining(","));
        String answer = "average=" + ModernSocketAlgorithms.decimal(average)
                + ";stddev=" + ModernSocketAlgorithms.decimal(stddev)
                + ";p95=" + ModernSocketAlgorithms.decimal(p95);
        return challenge("STRING:" + data, answer);
    }

    private static GeneratedChallenge q1931(long seed) {
        String payload = sentence(new SplittableRandom(seed));
        String normalized = TextAlgorithms.normalizeWords(payload);
        String[] words = normalized.split(" ");
        String longest = Arrays.stream(words)
                .sorted(Comparator.comparingInt(String::length).reversed().thenComparing(String::compareTo))
                .findFirst().orElseThrow();
        int hash = normalized.chars().sum() % 10_000;
        return challenge(payload, "words=" + words.length + ";longest=" + longest + ";hash=" + hash);
    }

    private static GeneratedChallenge q1932(long seed) {
        String payload = logLevels(new SplittableRandom(seed), true);
        return challenge(payload, logCounts(payload, true));
    }

    private static GeneratedChallenge ticket(long seed, boolean advanced) {
        var random = new SplittableRandom(seed);
        String id = "T" + random.nextInt(1_000, 10_000);
        String priority = PRIORITIES.get(random.nextInt(PRIORITIES.size()));
        int hours = random.nextInt(1, 121);
        boolean breached;
        String action;
        if (advanced) {
            int threshold = switch (priority) {
                case "CRITICAL" -> 2;
                case "HIGH" -> 8;
                case "MEDIUM" -> 24;
                default -> 72;
            };
            breached = hours > threshold;
            action = !breached ? "MONITOR"
                    : ("CRITICAL".equals(priority) || hours > 96) ? "ESCALATE_L2" : "ESCALATE_L1";
        } else {
            breached = ("CRITICAL".equals(priority) && hours > 4)
                    || ("HIGH".equals(priority) && hours > 12) || hours > 48;
            action = breached ? "ESCALATE" : "MONITOR";
        }
        String common = id + "|" + priority + "|" + hours + "|";
        return challenge("TICKET_SLA:" + common + "false|",
                common + breached + "|" + action);
    }

    private static GeneratedChallenge order(long seed, boolean advanced) {
        var random = new SplittableRandom(seed);
        String id = "O" + random.nextInt(1_000, 10_000);
        double subtotal = PhaseFourValues.round2(random.nextDouble(100, 2_000));
        double shipping = PhaseFourValues.round2(random.nextDouble(0, 50));
        double discount = random.nextInt(0, 31);
        double total = PhaseFourValues.round2(subtotal * (1 - discount / 100) + shipping);
        String status = advanced ? total >= 1_500 ? "VIP_REVIEW"
                : total >= 800 ? "REVIEW" : "READY" : total >= 1_000 ? "REVIEW" : "READY";
        String common = id + "|" + ModernSocketAlgorithms.decimal(subtotal) + "|"
                + ModernSocketAlgorithms.decimal(shipping) + "|"
                + ModernSocketAlgorithms.decimal(discount) + "|";
        return challenge("ORDER_TOTAL:" + common + "0.00|PENDING",
                common + ModernSocketAlgorithms.decimal(total) + "|" + status);
    }

    private static String logCounts(String payload, boolean tokens) {
        int error = 0;
        int info = 0;
        int warn = 0;
        int token = 0;
        for (String row : payload.split("\\|\\|", -1)) {
            if (row.startsWith("ERROR")) error++;
            else if (row.startsWith("INFO")) info++;
            else if (row.startsWith("WARN")) warn++;
            if (row.contains("token=")) token++;
        }
        return "ERROR=" + error + ";INFO=" + info + ";WARN=" + warn
                + (tokens ? ";TOKEN=" + token : "");
    }

    private static String logLevels(SplittableRandom random, boolean tokens) {
        List<String> levels = List.of("ERROR", "INFO", "WARN");
        return IntStream.range(0, random.nextInt(5, 11)).mapToObj(index ->
                levels.get(random.nextInt(levels.size())) + " service=api" + index
                        + (tokens && random.nextBoolean() ? " token=t" + index : " code=NONE"))
                .collect(Collectors.joining("||"));
    }

    private static String sentence(SplittableRandom random) {
        List<String> words = List.of("payment", "ticket", "customer", "shipping", "refund");
        return IntStream.range(0, random.nextInt(7, 15))
                .mapToObj(index -> words.get(random.nextInt(words.size()))
                        + (index % 4 == 3 ? "," : ""))
                .collect(Collectors.joining(" ")) + ".";
    }

    private static int[] bytes(SplittableRandom random) {
        return IntStream.range(0, random.nextInt(12, 31))
                .map(index -> random.nextInt(0, 256)).toArray();
    }

    private static double[] doubles(SplittableRandom random) {
        return IntStream.range(0, random.nextInt(8, 18))
                .mapToDouble(index -> PhaseFourValues.round2(random.nextDouble(1, 200))).toArray();
    }

    private static String csv(int[] values) {
        return Arrays.stream(values).mapToObj(Integer::toString).collect(Collectors.joining(","));
    }

    private static GeneratedChallenge challenge(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }
}
