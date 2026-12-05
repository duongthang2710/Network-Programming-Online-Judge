package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.ObjectPayloads;
import vn.edu.ptit.npoj.transport.rmi.RmiObjectPayloadsTestSupport;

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

    @Test
    void correctedProductDiscountAndEmployeeNormalizationMatchStatements() {
        assertThat(challenge("JNP-983").expectedAnswer()).endsWith("|10");

        var employee = challenge("JNP-1001");
        assertThat(employee.payload()).endsWith("|12000.00|2020-10-15");
        assertThat(employee.expectedAnswer()).endsWith("|12480.00|15/10/2020");
    }

    @Test
    void legacyTcpAndUdpProfilesUseTheirPublishedObjectTypes() {
        assertThat(ObjectPayloads.tcpObject(challenge("JNP-917").payload()))
                .isInstanceOf(TCP.Laptop.class);
        assertThat(ObjectPayloads.tcpObject(challenge("JNP-918").payload()))
                .isInstanceOf(TCP.Customer.class);
        assertThat(ObjectPayloads.tcpObject(challenge("JNP-1449").payload()))
                .isInstanceOf(TCP.Address.class);
        assertThat(ObjectPayloads.udpObject(challenge("JNP-937").payload()))
                .isInstanceOf(UDP.Product.class);
        assertThat(ObjectPayloads.udpObject(challenge("JNP-1000").payload()))
                .isInstanceOf(UDP.Book.class);
    }

    @Test
    void legacyRmiProfilesUseTheirPublishedObjectTypesAndAnswers() {
        assertThat(RmiObjectPayloadsTestSupport.decode(challenge("JNP-1002").payload()))
                .isInstanceOf(RMI.ProductX.class);
        assertThat(RmiObjectPayloadsTestSupport.decode(challenge("JNP-1341").payload()))
                .isInstanceOf(RMI.Employee.class);
        assertThat(RmiObjectPayloadsTestSupport.decode(challenge("JNP-1342").payload()))
                .isInstanceOf(RMI.Book.class);
        assertThat(RmiObjectPayloadsTestSupport.decode(challenge("JNP-1343").payload()))
                .isInstanceOf(RMI.BookX.class);
        assertThat(RmiObjectPayloadsTestSupport.decode(challenge("JNP-1344").payload()))
                .isInstanceOf(RMI.Student.class);
        assertThat(RmiObjectPayloadsTestSupport.decode(challenge("JNP-1345").payload()))
                .isInstanceOf(RMI.Event.class);
        assertThat(RmiObjectPayloadsTestSupport.decode(challenge("JNP-1346").payload()))
                .isInstanceOf(RMI.Order.class);
        assertThat(RmiObjectPayloadsTestSupport.decode(challenge("JNP-1347").payload()))
                .isInstanceOf(RMI.Ticket.class);

        assertThat(challenge("JNP-1002").expectedAnswer()).endsWith("|10");
        assertThat(challenge("JNP-1341").expectedAnswer()).endsWith("|1210.00");
        assertThat(challenge("JNP-1343").expectedAnswer()).endsWith("|Mn8474");
        assertThat(challenge("JNP-1347").expectedAnswer()).endsWith("|CT061593");
    }

    private vn.edu.ptit.npoj.domain.judge.GeneratedChallenge challenge(String alias) {
        return family.handlers().stream().filter(handler -> handler.alias().equals(alias))
                .findFirst().orElseThrow().generate(1L);
    }
}
