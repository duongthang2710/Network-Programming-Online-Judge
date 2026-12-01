package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class LegacyWebServiceQuestionFamilyTest {
    private final LegacyWebServiceQuestionFamily family = new LegacyWebServiceQuestionFamily();

    @Test
    void registersDataAndCharacterProfiles() {
        assertThat(family.handlers()).hasSize(20);
        assertThat(family.handlers()).filteredOn(handler -> handler.protocolType() == ProtocolType.WS_DATA)
                .hasSize(11);
        assertThat(family.handlers()).filteredOn(handler -> handler.protocolType() == ProtocolType.WS_CHARACTER)
                .hasSize(9);
    }

    @Test
    void everyProfileProducesAnAcceptedAnswer() {
        for (var handler : family.handlers()) {
            var challenge = handler.generate(2026L);
            assertThat(handler.judge(challenge.expectedAnswer(), challenge.expectedAnswer()).name())
                    .isEqualTo("ACCEPTED");
        }
    }
}
