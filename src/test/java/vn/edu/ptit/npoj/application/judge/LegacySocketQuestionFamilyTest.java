package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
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

        assertThat(challenge.payload())
                .isEqualTo("ptit.edu, example.com, fit.edu, portal.vn");
        assertThat(challenge.expectedAnswer()).isEqualTo("ptit.edu, fit.edu");
        assertThat(handler.judge(challenge.expectedAnswer(), "ptit.edu,fit.edu").name())
                .isEqualTo("WRONG_ANSWER");
    }
}
