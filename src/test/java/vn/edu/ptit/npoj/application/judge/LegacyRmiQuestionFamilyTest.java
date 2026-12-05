package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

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
        assertThat(challenge("JNP-1312").expectedAnswer()).isEqualTo("GHI^_`");
        assertThat(challenge("JNP-1313").expectedAnswer()).isEqualTo("65,3,66,2,67,1");
        assertThat(challenge("JNP-1316").expectedAnswer()).isEqualTo("010100177");
        assertThat(challenge("JNP-1317").expectedAnswer()).isEqualTo("7,0");
        assertThat(challenge("JNP-1318").expectedAnswer()).isEqualTo("2,4,6,1,3,5");
        assertThat(challenge("JNP-1319").expectedAnswer()).isEqualTo("3,1");
        assertThat(challenge("JNP-1320").expectedAnswer()).isEqualTo("4,3");

        assertThat(challenge("JNP-1322").payload()).isEqualTo("STRING:9,2,7,4,3;3");
        assertThat(challenge("JNP-1329").expectedAnswer()).isEqualTo("5;10,10,5,2,1");
        assertThat(challenge("JNP-1330").payload()).isEqualTo("STRING:1,3,5");
        assertThat(challenge("JNP-1330").expectedAnswer()).isEqualTo("1,5,3");
        assertThat(challenge("JNP-1331").payload()).isEqualTo("lipps asvph");
        assertThat(challenge("JNP-1339").expectedAnswer()).isEqualTo("name: judge; port: 2209");
    }

    private vn.edu.ptit.npoj.domain.judge.GeneratedChallenge challenge(String alias) {
        return family.handlers().stream().filter(handler -> handler.alias().equals(alias))
                .findFirst().orElseThrow().generate(1L);
    }
}
