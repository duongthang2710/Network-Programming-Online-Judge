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
}
