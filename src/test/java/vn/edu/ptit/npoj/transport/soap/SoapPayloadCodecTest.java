package vn.edu.ptit.npoj.transport.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import SOAP.Customer;
import org.junit.jupiter.api.Test;

class SoapPayloadCodecTest {
    @Test
    void decodesCharacterProfilesAndCanonicalizesAnswers() {
        assertThat(SoapPayloadCodec.string("STRING:Hello World")).isEqualTo("Hello World");
        assertThat(SoapPayloadCodec.stringArray("STRING_ARRAY:INFO first\u001eERROR second"))
                .containsExactly("INFO first", "ERROR second");
        assertThat(SoapPayloadCodec.characterArray("CHAR_ARRAY:100,97,99"))
                .containsExactly(100, 97, 99);
        assertThat(SoapPayloadCodec.encodeIntegers(List.of(97, 99, 100)))
                .isEqualTo("[97,99,100]");
        assertThat(SoapPayloadCodec.encodeStrings(List.of("101|5", "111|7")))
                .isEqualTo("101|5\u001e111|7");
    }

    @Test
    void decodesAndCanonicalizesObjectProfiles() {
        var product = SoapPayloadCodec.product("PRODUCT_Y:Laptop|1000|10|5|0");
        product.setFinalPrice(1045);
        assertThat(SoapPayloadCodec.encode(product)).isEqualTo("Laptop|1000|10|5|1045");

        var customers = SoapPayloadCodec.customers(
                "CUSTOMERS:HC700|8|9000\u001eHC701|4|3000");
        assertThat(customers).extracting(Customer::getCustomerId)
                .containsExactly("HC700", "HC701");
        assertThat(SoapPayloadCodec.encodeCustomers(customers))
                .isEqualTo("HC700|8|9000\u001eHC701|4|3000");
        assertThat(SoapPayloadCodec.encodeCustomers(List.of())).isEqualTo("[]");
    }

    @Test
    void rejectsUnknownOrAmbiguousPayloads() {
        assertThatThrownBy(() -> SoapPayloadCodec.product("UNKNOWN:value"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SoapPayloadCodec.encodeStrings(List.of("reserved\u001evalue")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
