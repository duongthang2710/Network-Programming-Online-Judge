package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class LegacySocketQuestionFamilyTest {
    private final LegacySocketQuestionFamily family = new LegacySocketQuestionFamily();

    @Test
    void registersEveryNonObjectLegacySocketAlias() {
        var handlers = family.handlers();
        assertThat(handlers).hasSize(46);
        assertThat(handlers.stream().map(handler -> handler.alias()).collect(Collectors.toSet()))
                .contains("JNP-600", "JNP-800", "JNP-1450", "JNP-1455")
                .doesNotContain("JNP-917", "JNP-937");
    }

    @Test
    void generatorsAreDeterministicAndProduceJudgeableChallenges() {
        for (var handler : family.handlers()) {
            var first = handler.generate(12345L);
            var second = handler.generate(12345L);
            assertThat(first).isEqualTo(second);
            assertThat(first.payload()).isNotBlank();
            assertThat(first.expectedAnswer()).isNotBlank();
            assertThat(handler.judge(first.expectedAnswer(), first.expectedAnswer()).name())
                    .isEqualTo("ACCEPTED");
        }
    }

    @Test
    void jnp600UsesPtitCommaSpaceFormatting() {
        var handler = family.handlers().stream()
                .filter(candidate -> candidate.alias().equals("JNP-600"))
                .findFirst()
                .orElseThrow();
        var challenge = handler.generate(1L);

        assertThat(challenge.payload()).contains(", ");
        String expected = java.util.Arrays.stream(challenge.payload().split(", "))
                .filter(value -> value.endsWith(".edu"))
                .collect(Collectors.joining(", "));
        assertThat(challenge.expectedAnswer()).isEqualTo(expected);
        assertThat(handler.judge(challenge.expectedAnswer(), expected.replace(", ", ",")).name())
                .isEqualTo("WRONG_ANSWER");
    }

    @Test
    void correctedLegacyAnswersAndNioFramesMatchPublishedContracts() {
        assertThat(challenge("JNP-803").expectedAnswer()).matches("[a-z]:([1-9]\\d*,)+");
        assertThat(challenge("JNP-1448").expectedAnswer()).doesNotContain("1");
        assertThat(challenge("JNP-1450").expectedAnswer()).contains(",").doesNotContain(";");

        assertThat(challenge("JNP-1451").payload().split(Q1561Handler.FRAME_SEPARATOR, -1))
                .hasSize(3);
        for (String alias : Set.of("JNP-1452", "JNP-1454", "JNP-1455")) {
            assertThat(challenge(alias).payload().split(Q1561Handler.FRAME_SEPARATOR, -1))
                    .hasSize(2);
        }
        assertThat(challenge("JNP-1453").payload().split(Q1561Handler.FRAME_SEPARATOR, -1))
                .hasSize(3);
        assertThat(challenge("JNP-1453").payload().replace(Q1561Handler.FRAME_SEPARATOR, ""))
                .contains("ip=10.0.", ";method=GET;path=/api/", ";status=");

        String[] bigNumbers = challenge("JNP-1450").payload().split(";", -1);
        assertThat(bigNumbers[0]).hasSizeBetween(25, 50).matches("\\d+");
        assertThat(bigNumbers[1]).hasSizeBetween(20, 40).matches("\\d+");
    }

    @Test
    void legacyTypedStreamsCarryTheTypesAndOrderStatedByTheQuestions() {
        assertThat(challenge("JNP-800").payload()).matches("\\d+,\\d+")
                .doesNotContain("LEGACY_");
        assertThat(challenge("JNP-914").payload()).matches("[a-z ]+;\\d+")
                .doesNotContain("LEGACY_");
        assertThat(challenge("JNP-916").payload()).contains(";")
                .doesNotContain("INPUT_LINES:", "\u001f");
        assertThat(challenge("JNP-989").payload())
                .doesNotContain("TWO_ANSWER_LINES:", "\u001f").contains(" ");
        assertThat(challenge("JNP-995").payload()).matches("\\d+")
                .doesNotContain("LEGACY_");
        assertThat(challenge("JNP-1446").payload()).matches("\\d+;-?\\d+(,-?\\d+)+")
                .doesNotContain("LEGACY_");
    }

    @Test
    void everyLegacyTcpDataAnswerIsDerivedFromItsGeneratedInput() {
        var pair = challenge("JNP-800");
        int[] pairValues = java.util.Arrays.stream(pair.payload().split(","))
                .mapToInt(Integer::parseInt).toArray();
        assertThat(pair.expectedAnswer())
                .isEqualTo((pairValues[0] + pairValues[1]) + ";" + (pairValues[0] * pairValues[1]));

        var caesar = challenge("JNP-914");
        String[] caesarValues = caesar.payload().split(";", -1);
        int shift = Integer.parseInt(caesarValues[1]);
        String decoded = caesarValues[0].chars().map(value -> value == ' ' ? value
                        : 'a' + Math.floorMod(value - 'a' - shift, 26))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
        assertThat(caesar.expectedAnswer()).isEqualTo(decoded);

        var dice = challenge("JNP-981");
        int[] rolls = java.util.Arrays.stream(dice.payload().split(","))
                .mapToInt(Integer::parseInt).toArray();
        int[] counts = new int[6];
        for (int roll : rolls) counts[roll - 1]++;
        assertThat(dice.expectedAnswer()).isEqualTo(java.util.Arrays.stream(counts)
                .mapToObj(count -> Float.toString((float) count / rolls.length))
                .collect(Collectors.joining(",")));

        var statistics = challenge("JNP-988");
        int[] values = java.util.Arrays.stream(statistics.payload().split(","))
                .mapToInt(Integer::parseInt).toArray();
        int sum = java.util.Arrays.stream(values).sum();
        float average = (float) sum / values.length;
        float variance = 0;
        for (int value : values) variance += (value - average) * (value - average);
        variance /= values.length;
        assertThat(statistics.expectedAnswer()).isEqualTo(sum + ";" + average + ";" + variance);

        var binary = challenge("JNP-995");
        int decimal = Integer.parseInt(binary.payload());
        assertThat(binary.expectedAnswer()).isEqualTo(Integer.toBinaryString(decimal));

        var binaryHex = challenge("JNP-996");
        decimal = Integer.parseInt(binaryHex.payload());
        assertThat(binaryHex.expectedAnswer()).isEqualTo(Integer.toBinaryString(decimal) + ";"
                + Integer.toHexString(decimal).toUpperCase(java.util.Locale.ROOT));

        var blocks = challenge("JNP-1446");
        String[] blockInput = blocks.payload().split(";", -1);
        int size = Integer.parseInt(blockInput[0]);
        int[] blockValues = java.util.Arrays.stream(blockInput[1].split(","))
                .mapToInt(Integer::parseInt).toArray();
        for (int start = 0; start < blockValues.length; start += size) {
            for (int left = start, right = Math.min(start + size, blockValues.length) - 1;
                    left < right; left++, right--) {
                int swap = blockValues[left]; blockValues[left] = blockValues[right]; blockValues[right] = swap;
            }
        }
        assertThat(blocks.expectedAnswer()).isEqualTo(java.util.Arrays.stream(blockValues)
                .mapToObj(Integer::toString).collect(Collectors.joining(",")));
    }

    @Test
    void everyLegacySocketQuestionVariesAcrossAttemptSeeds() {
        for (var handler : family.handlers()) {
            long variants = IntStream.range(1, 9)
                    .mapToObj(handler::generate)
                    .map(challenge -> challenge.payload() + "\u0000" + challenge.expectedAnswer())
                    .distinct().count();
            assertThat(variants).as(handler.alias()).isGreaterThan(1);
        }
    }

    @Test
    void jnp916VariesBySeedAndDerivesItsAnswerFromTheTwoPublicStrings() {
        var handler = family.handlers().stream()
                .filter(candidate -> candidate.alias().equals("JNP-916"))
                .findFirst().orElseThrow();
        var first = handler.generate(101L);
        var second = handler.generate(202L);

        assertThat(first.payload()).isNotEqualTo(second.payload());
        String[] values = first.payload().split(";", -1);
        assertThat(values).hasSize(2);
        String expected = values[0].chars().filter(value -> values[1].indexOf(value) < 0)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
        assertThat(first.expectedAnswer()).isEqualTo(expected);
    }

    private vn.edu.ptit.npoj.domain.judge.GeneratedChallenge challenge(String alias) {
        return family.handlers().stream().filter(handler -> handler.alias().equals(alias))
                .findFirst().orElseThrow().generate(123L);
    }
}
