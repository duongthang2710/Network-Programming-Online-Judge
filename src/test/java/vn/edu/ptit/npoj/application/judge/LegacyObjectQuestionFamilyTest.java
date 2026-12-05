package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.stream.IntStream;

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
        var product = challenge("JNP-983");
        String[] productInput = product.payload().split("\\|");
        int expectedDiscount = productInput[2].substring(0, productInput[2].indexOf('.')).chars()
                .map(value -> value - '0').sum();
        assertThat(product.expectedAnswer()).endsWith("|" + expectedDiscount);

        var employee = challenge("JNP-1001");
        String[] input = employee.payload().split("\\|");
        String[] answer = employee.expectedAnswer().split("\\|");
        int yearDigitSum = input[3].substring(0, 4).chars().map(value -> value - '0').sum();
        double expectedSalary = Double.parseDouble(input[2]) * (1 + yearDigitSum / 100.0);
        assertThat(Double.parseDouble(answer[2])).isCloseTo(expectedSalary,
                org.assertj.core.data.Offset.offset(0.01));
        assertThat(answer[3]).matches("\\d{2}/\\d{2}/\\d{4}");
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

        for (String alias : new String[] {"JNP-1002", "JNP-1341", "JNP-1343", "JNP-1347"}) {
            var generated = challenge(alias);
            assertThat(generated.expectedAnswer()).doesNotEndWith("|");
            assertThat(family.handlers().stream().filter(handler -> handler.alias().equals(alias))
                    .findFirst().orElseThrow().judge(generated.expectedAnswer(), generated.expectedAnswer()).name())
                    .isEqualTo("ACCEPTED");
        }
    }

    @Test
    void everyLegacyObjectQuestionVariesAcrossAttemptSeeds() {
        for (var handler : family.handlers()) {
            long variants = IntStream.range(1, 9).mapToObj(handler::generate)
                    .map(challenge -> challenge.payload() + "\u0000" + challenge.expectedAnswer())
                    .distinct().count();
            assertThat(variants).as(handler.alias()).isGreaterThan(1);
        }
    }

    @Test
    void webServiceProductUsesTheSameDecimalCanonicalizationAsTheSoapAdapter() {
        var generated = challenge("JNP-1431");
        String[] input = generated.payload().substring("PRODUCT_Y:".length()).split("\\|");
        String[] answer = generated.expectedAnswer().split("\\|");
        double result = Double.parseDouble(input[1]) * (1 + Double.parseDouble(input[2]) / 100.0)
                * (1 - Double.parseDouble(input[3]) / 100.0);
        assertThat(answer).containsExactly(input[0], input[1], input[2], input[3],
                BigDecimal.valueOf(result).stripTrailingZeros().toPlainString());
    }

    private vn.edu.ptit.npoj.domain.judge.GeneratedChallenge challenge(String alias) {
        return family.handlers().stream().filter(handler -> handler.alias().equals(alias))
                .findFirst().orElseThrow().generate(1L);
    }
}
