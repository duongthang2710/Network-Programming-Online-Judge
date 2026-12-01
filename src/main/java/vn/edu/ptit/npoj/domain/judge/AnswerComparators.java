package vn.edu.ptit.npoj.domain.judge;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;

import vn.edu.ptit.npoj.domain.attempt.Verdict;

public final class AnswerComparators {
    private AnswerComparators() {
    }

    public static AnswerComparator exactText() {
        return normalized(Function.identity());
    }

    public static AnswerComparator integer() {
        return parsed(value -> new BigInteger(value.trim()));
    }

    public static AnswerComparator decimal(BigDecimal tolerance) {
        Objects.requireNonNull(tolerance, "tolerance");
        if (tolerance.signum() < 0) throw new IllegalArgumentException("Tolerance must not be negative");
        return (expected, submitted) -> {
            if (submitted == null || submitted.isBlank()) return Verdict.FORMAT_ERROR;
            try {
                BigDecimal expectedValue = new BigDecimal(expected.trim());
                BigDecimal submittedValue = new BigDecimal(submitted.trim());
                return expectedValue.subtract(submittedValue).abs().compareTo(tolerance) <= 0
                        ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
            } catch (RuntimeException exception) {
                return Verdict.FORMAT_ERROR;
            }
        };
    }

    public static AnswerComparator unorderedTokens(String delimiterRegex) {
        Pattern delimiter = Pattern.compile(delimiterRegex);
        return normalized(value -> {
            String[] tokens = delimiter.split(value.trim(), -1);
            if (tokens.length == 0 || Arrays.stream(tokens).anyMatch(String::isBlank)) {
                throw new IllegalArgumentException("Token answer contains an empty value");
            }
            Arrays.sort(tokens);
            return String.join("\u001f", tokens);
        });
    }

    public static AnswerComparator matching(String answerRegex) {
        Pattern answerPattern = Pattern.compile(answerRegex);
        return (expected, submitted) -> {
            if (submitted == null || !answerPattern.matcher(submitted.trim()).matches()) {
                return Verdict.FORMAT_ERROR;
            }
            return expected.trim().equals(submitted.trim()) ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
        };
    }

    private static AnswerComparator normalized(Function<String, String> normalizer) {
        return (expected, submitted) -> {
            if (submitted == null || submitted.isBlank()) return Verdict.FORMAT_ERROR;
            try {
                return normalizer.apply(expected.trim()).equals(normalizer.apply(submitted.trim()))
                        ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
            } catch (RuntimeException exception) {
                return Verdict.FORMAT_ERROR;
            }
        };
    }

    private static <T> AnswerComparator parsed(Function<String, T> parser) {
        return (expected, submitted) -> {
            if (submitted == null || submitted.isBlank()) return Verdict.FORMAT_ERROR;
            try {
                return parser.apply(expected).equals(parser.apply(submitted))
                        ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
            } catch (RuntimeException exception) {
                return Verdict.FORMAT_ERROR;
            }
        };
    }
}
