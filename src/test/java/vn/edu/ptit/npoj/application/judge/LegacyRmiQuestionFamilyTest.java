package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class LegacyRmiQuestionFamilyTest {
    private final LegacyRmiQuestionFamily family = new LegacyRmiQuestionFamily();

    @Test
    void registersThirtyPrimitiveAndCharacterAliases() {
        assertThat(family.handlers()).hasSize(30);
        assertThat(family.handlers()).filteredOn(handler -> handler.protocolType() == ProtocolType.RMI_BYTE)
                .hasSize(10);
        assertThat(family.handlers()).filteredOn(handler -> handler.protocolType() == ProtocolType.RMI_DATA)
                .hasSize(10);
        assertThat(family.handlers()).filteredOn(handler -> handler.protocolType() == ProtocolType.RMI_CHARACTER)
                .hasSize(10);
    }

    @Test
    void everyProfileGeneratesDeterministicAcceptedAnswer() {
        for (var handler : family.handlers()) {
            var challenge = handler.generate(99L);
            assertThat(challenge.payload()).isNotBlank();
            assertThat(challenge.expectedAnswer()).isNotBlank();
            assertThat(handler.generate(99L)).isEqualTo(challenge);
            assertThat(handler.judge(challenge.expectedAnswer(), challenge.expectedAnswer()).name())
                    .isEqualTo("ACCEPTED");
        }
    }

    @Test
    void correctedPrimitiveProfilesUseThePublishedPayloadAndAnswerTypes() {
        assertThat(challenge("JNP-1312").payload()).matches("\\d+(,\\d+)+");
        assertThat(challenge("JNP-1313").expectedAnswer()).matches("\\d+(,\\d+)+");
        assertThat(challenge("JNP-1316").expectedAnswer()).matches("[0-7]+");
        assertThat(challenge("JNP-1317").expectedAnswer()).matches("\\d+,\\d+");
        assertThat(challenge("JNP-1318").expectedAnswer()).matches("\\d+(,\\d+)+");
        assertThat(challenge("JNP-1319").expectedAnswer()).matches("\\d+,\\d+");
        assertThat(challenge("JNP-1320").expectedAnswer()).matches("\\d+,\\d+");

        assertThat(challenge("JNP-1322").payload()).startsWith("STRING:").contains(";");
        assertThat(challenge("JNP-1329").expectedAnswer()).matches("\\d+;(10|5|2|1)(,(10|5|2|1))*");
        assertThat(challenge("JNP-1330").payload()).startsWith("STRING:");
        assertThat(challenge("JNP-1330").expectedAnswer()).matches("\\d+(,\\d+)+");
        assertThat(challenge("JNP-1331").payload()).matches("[a-z ]+");
        assertThat(challenge("JNP-1339").expectedAnswer()).matches("name: [a-z]+; port: \\d+");
    }

    @Test
    void everyLegacyRmiQuestionVariesAcrossAttemptSeeds() {
        for (var handler : family.handlers()) {
            long variants = IntStream.range(1, 9).mapToObj(handler::generate)
                    .map(challenge -> challenge.payload() + "\u0000" + challenge.expectedAnswer())
                    .distinct().count();
            assertThat(variants).as(handler.alias()).isGreaterThan(1);
        }
    }

    private vn.edu.ptit.npoj.domain.judge.GeneratedChallenge challenge(String alias) {
        return family.handlers().stream().filter(handler -> handler.alias().equals(alias))
                .findFirst().orElseThrow().generate(1L);
    }
}
