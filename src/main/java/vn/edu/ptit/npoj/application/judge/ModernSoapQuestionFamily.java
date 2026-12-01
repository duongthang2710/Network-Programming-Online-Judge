package vn.edu.ptit.npoj.application.judge;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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
public class ModernSoapQuestionFamily implements QuestionHandlerFamily {
    private static final String SEPARATOR = "\u001e";

    @Override public String name() { return "modern-soap"; }

    @Override
    public Collection<QuestionHandler> handlers() {
        return List.of(
                handler("Q2212", ProtocolType.SOAP_DATA, ModernSoapQuestionFamily::q2212),
                handler("Q2213", ProtocolType.SOAP_DATA, ModernSoapQuestionFamily::q2213),
                handler("Q2241", ProtocolType.SOAP_DATA, ModernSoapQuestionFamily::q2241),
                handler("Q2242", ProtocolType.SOAP_DATA, ModernSoapQuestionFamily::q2242),
                handler("Q2221", ProtocolType.SOAP_CHARACTER, ModernSoapQuestionFamily::q2221),
                handler("Q2222", ProtocolType.SOAP_CHARACTER, ModernSoapQuestionFamily::q2222),
                handler("Q2223", ProtocolType.SOAP_CHARACTER, seed -> maskedLogs(seed, false)),
                handler("Q2251", ProtocolType.SOAP_CHARACTER, ModernSoapQuestionFamily::q2251),
                handler("Q2252", ProtocolType.SOAP_CHARACTER, seed -> maskedLogs(seed, true)),
                handler("Q2231", ProtocolType.SOAP_OBJECT, seed -> product(seed, 1)),
                handler("Q2232", ProtocolType.SOAP_OBJECT, seed -> product(seed, 2)),
                handler("Q2233", ProtocolType.SOAP_OBJECT, seed -> customers(seed, false)),
                handler("Q2261", ProtocolType.SOAP_OBJECT, seed -> product(seed, 1)),
                handler("Q2262", ProtocolType.SOAP_OBJECT, seed -> customers(seed, true))
        );
    }

    private static QuestionHandler handler(
            String alias, ProtocolType protocol, LongFunction<GeneratedChallenge> generator
    ) {
        return new DeclarativeQuestionHandler(
                alias, protocol, generator, AnswerComparators.exactText());
    }

    private static GeneratedChallenge q2212(long seed) {
        int[] values = integers(new SplittableRandom(seed));
        int sum = Arrays.stream(values).filter(value -> value % 2 == 0).sum();
        return challenge(csv(values), Integer.toString(sum));
    }

    private static GeneratedChallenge q2213(long seed) {
        int[] values = integers(new SplittableRandom(seed));
        long even = Arrays.stream(values).filter(value -> value % 2 == 0).count();
        return challenge(csv(values), "[EVEN=" + even + ",ODD=" + (values.length - even) + "]");
    }

    private static GeneratedChallenge q2241(long seed) {
        int[] values = integers(new SplittableRandom(seed));
        long primes = Arrays.stream(values).filter(NumericAlgorithms::isPrime).count();
        long checksum = IntStream.range(0, values.length)
                .mapToLong(index -> (long) (index + 1) * values[index]).sum() % 100_000;
        return challenge(csv(values), "primeCount=" + primes + ";checksum=" + checksum);
    }

    private static GeneratedChallenge q2242(long seed) {
        int[] values = integers(new SplittableRandom(seed));
        int min = Arrays.stream(values).min().orElseThrow();
        int max = Arrays.stream(values).max().orElseThrow();
        long gcd = Arrays.stream(values).mapToLong(value -> value)
                .reduce(0, NumericAlgorithms::gcd);
        return challenge(csv(values), "[" + min + "," + max + "," + gcd + "," + (max - min) + "]");
    }

    private static GeneratedChallenge q2221(long seed) {
        String payload = randomToken(new SplittableRandom(seed), 16);
        return challenge("STRING:" + payload, new StringBuilder(payload).reverse().toString());
    }

    private static GeneratedChallenge q2222(long seed) {
        String payload = sentence(new SplittableRandom(seed));
        return challenge("STRING:" + payload, TextAlgorithms.slug(payload));
    }

    private static GeneratedChallenge q2251(long seed) {
        String payload = sentence(new SplittableRandom(seed));
        return challenge("STRING:" + payload, ModernSocketAlgorithms.topBigrams(payload));
    }

    private static GeneratedChallenge maskedLogs(long seed, boolean sorted) {
        var random = new SplittableRandom(seed);
        List<String> logs = IntStream.range(0, random.nextInt(5, 10)).mapToObj(index ->
                List.of("INFO", "WARN", "ERROR").get(random.nextInt(3))
                        + " user=u" + index + " email=u" + index + "@example.com phone=0"
                        + random.nextInt(100_000_000, 1_000_000_000) + " token=t" + index)
                .toList();
        List<String> answer = logs.stream().map(TextAlgorithms::maskNetworkLabSensitive).toList();
        if (sorted) {
            var order = java.util.Map.of("ERROR", 0, "WARN", 1, "INFO", 2);
            answer = answer.stream().sorted(Comparator.comparingInt(
                    value -> order.get(value.substring(0, value.indexOf(' '))))).toList();
        }
        return challenge("STRING_ARRAY:" + String.join(SEPARATOR, logs),
                String.join(SEPARATOR, answer));
    }

    private static GeneratedChallenge product(long seed, int formula) {
        var random = new SplittableRandom(seed);
        String name = "Product" + random.nextInt(100, 1_000);
        double price = PhaseFourValues.round2(random.nextDouble(50, 1_500));
        double tax = random.nextInt(0, 21);
        double discount = random.nextInt(0, 31);
        double result = formula == 2
                ? PhaseFourValues.round2(price * (1 + tax / 100) - discount)
                : PhaseFourValues.round2(price * (1 + tax / 100) * (1 - discount / 100));
        String common = name + "|" + plain(price) + "|" + plain(tax) + "|" + plain(discount) + "|";
        return challenge("PRODUCT_Y:" + common + "0", common + plain(result));
    }

    private static GeneratedChallenge customers(long seed, boolean vip) {
        var random = new SplittableRandom(seed);
        List<CustomerValue> values = IntStream.range(0, random.nextInt(7, 13))
                .mapToObj(index -> new CustomerValue("HC" + (700 + index),
                        random.nextInt(1, 11), PhaseFourValues.round2(random.nextDouble(500, 12_000))))
                .toList();
        List<CustomerValue> selected = values.stream()
                .filter(value -> vip
                        ? value.purchaseCount() >= 6 && value.totalSpent() >= 4_000
                        : value.purchaseCount() >= 5 && value.totalSpent() > 5_000)
                .toList();
        if (vip) {
            selected = selected.stream().sorted(Comparator.comparingDouble(
                    CustomerValue::totalSpent).reversed().thenComparing(CustomerValue::customerId)).toList();
        }
        return challenge("CUSTOMERS:" + joinCustomers(values), joinCustomers(selected));
    }

    private static String joinCustomers(List<CustomerValue> values) {
        if (values.isEmpty()) return "[]";
        return values.stream().map(value -> value.customerId() + "|" + value.purchaseCount()
                + "|" + plain(value.totalSpent())).collect(Collectors.joining(SEPARATOR));
    }

    private static int[] integers(SplittableRandom random) {
        return IntStream.range(0, random.nextInt(8, 20))
                .map(index -> random.nextInt(1, 1_001)).toArray();
    }

    private static String sentence(SplittableRandom random) {
        List<String> words = List.of("ticket", "Payment", "shipping", "customer", "REFUND");
        return IntStream.range(0, 14).mapToObj(index -> words.get(random.nextInt(words.size())))
                .collect(Collectors.joining(" ")) + ".";
    }

    private static String randomToken(SplittableRandom random, int length) {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        return IntStream.range(0, length)
                .mapToObj(index -> Character.toString(alphabet.charAt(random.nextInt(alphabet.length()))))
                .collect(Collectors.joining());
    }

    private static String csv(int[] values) {
        return Arrays.stream(values).mapToObj(Integer::toString).collect(Collectors.joining(","));
    }

    private static String plain(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private static GeneratedChallenge challenge(String payload, String answer) {
        return new GeneratedChallenge(payload, answer);
    }

    private record CustomerValue(String customerId, int purchaseCount, double totalSpent) { }
}
