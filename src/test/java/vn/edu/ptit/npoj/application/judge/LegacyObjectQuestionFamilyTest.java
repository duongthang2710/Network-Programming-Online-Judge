package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class LegacyObjectQuestionFamilyTest {
    private final LegacyObjectQuestionFamily family = new LegacyObjectQuestionFamily();

    @Test
    void registersAllLegacyObjectAliases() {
        assertThat(family.handlers()).hasSize(25);
        assertThat(family.handlers()).filteredOn(handler -> handler.protocolType() == ProtocolType.TCP_OBJECT).hasSize(4);
        assertThat(family.handlers()).filteredOn(handler -> handler.protocolType() == ProtocolType.UDP_OBJECT).hasSize(3);
        assertThat(family.handlers()).filteredOn(handler -> handler.protocolType() == ProtocolType.RMI_OBJECT).hasSize(8);
        assertThat(family.handlers()).filteredOn(handler -> handler.protocolType() == ProtocolType.WS_OBJECT).hasSize(10);
    }

    @Test
    void profilesUsePublicArtifactsAndRemainDeterministic() {
        for (var handler : family.handlers()) {
            var challenge = handler.generate(42L);
            assertThat(handler.generate(42L)).isEqualTo(challenge);
            assertThat(handler.judge(challenge.expectedAnswer(), challenge.expectedAnswer()).name())
                    .isEqualTo("ACCEPTED");
        }
    }
}
