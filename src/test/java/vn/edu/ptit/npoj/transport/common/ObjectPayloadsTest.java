package vn.edu.ptit.npoj.transport.common;

import static org.assertj.core.api.Assertions.assertThat;

import TCP.Student;
import UDP.PricedProduct;
import org.junit.jupiter.api.Test;

class ObjectPayloadsTest {
    @Test
    void supportsTcpStudentProfile() {
        var value = (Student) ObjectPayloads.tcpObject(
                "STUDENT:2897|c3YwdW9uZQ|1.19|");
        value.setCode("SV0UONE");
        value.setGpaLetter("F");

        assertThat(ObjectPayloads.canonicalTcp(value))
                .isEqualTo("2897|U1YwVU9ORQ|1.19|F");
    }

    @Test
    void supportsUdpPricedProductProfile() {
        var value = (PricedProduct) ObjectPayloads.udpObject(
                "PRICED_PRODUCT:kYop10jO|U0tVLWQ2a2Nr|298.72|14.00|5.00|0.00");
        value.setFinalPrice(323.51);

        assertThat(ObjectPayloads.canonicalUdp(value))
                .isEqualTo("kYop10jO|U0tVLWQ2a2Nr|298.72|14.00|5.00|323.51");
    }
}
