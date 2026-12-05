package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.transport.tcp.TcpCharacterServer;
import vn.edu.ptit.npoj.transport.tcp.TcpDataServer;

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

    @Test
    void correctedLegacyAnswersAndNioFramesMatchPublishedContracts() {
        assertThat(challenge("JNP-803").expectedAnswer()).isEqualTo("r:6,9,12,");
        assertThat(challenge("JNP-1448").expectedAnswer()).isEqualTo("ko2b re2pek");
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
                .isEqualTo("ip=10.0.0.8;method=GET;path=/api/judge;status=200");

        String[] bigNumbers = challenge("JNP-1450").payload().split(";", -1);
        assertThat(bigNumbers[0]).hasSizeBetween(25, 50).matches("\\d+");
        assertThat(bigNumbers[1]).hasSizeBetween(20, 40).matches("\\d+");
    }

    @Test
    void legacyTypedStreamsCarryTheTypesAndOrderStatedByTheQuestions() {
        assertThat(challenge("JNP-800").payload())
                .isEqualTo(TcpDataServer.LEGACY_PAIR_PREFIX + "7,9");
        assertThat(challenge("JNP-914").payload())
                .isEqualTo(TcpDataServer.LEGACY_CAESAR_PREFIX + "khoor zruog;3");
        assertThat(challenge("JNP-916").payload())
                .isEqualTo(TcpCharacterServer.INPUT_LINES_PREFIX + "network"
                        + TcpCharacterServer.LINE_SEPARATOR + "work");
        assertThat(challenge("JNP-989").payload())
                .isEqualTo(TcpCharacterServer.TWO_ANSWER_LINES_PREFIX
                        + "lap trinh mang may tinh");
        assertThat(challenge("JNP-995").payload())
                .isEqualTo(TcpDataServer.LEGACY_SINGLE_INT_PREFIX + "42");
        assertThat(challenge("JNP-1446").payload())
                .isEqualTo(TcpDataServer.LEGACY_BLOCK_PREFIX + "3;1,2,3,4,5,6,7,8");
    }

    private vn.edu.ptit.npoj.domain.judge.GeneratedChallenge challenge(String alias) {
        return family.handlers().stream().filter(handler -> handler.alias().equals(alias))
                .findFirst().orElseThrow().generate(123L);
    }
}
