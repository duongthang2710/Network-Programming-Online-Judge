package vn.edu.ptit.npoj.transport.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class SoapServiceAdapterTest {
    private static final Set<ProtocolType> CHARACTER_PROTOCOLS =
            Set.of(ProtocolType.SOAP_CHARACTER, ProtocolType.WS_CHARACTER);
    private static final Set<ProtocolType> OBJECT_PROTOCOLS =
            Set.of(ProtocolType.SOAP_OBJECT, ProtocolType.WS_OBJECT);

    @Test
    void characterAdapterRoutesLegacyAndModernQuestionsThroughOneEndpoint() {
        var judge = mock(NetworkJudge.class);
        when(judge.beginOneOf("B21DCCN001", "CHAR001", CHARACTER_PROTOCOLS))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), null,
                        "STRING_ARRAY:one\u001etwo", ProtocolType.SOAP_CHARACTER));
        when(judge.submitForCredentialsOneOf(
                "B21DCCN001", "CHAR001", "two\u001eone", CHARACTER_PROTOCOLS))
                .thenReturn(Verdict.ACCEPTED);
        var adapter = new SoapCharacterServiceAdapter(judge);

        assertThat(adapter.requestStringArray("B21DCCN001", "CHAR001"))
                .containsExactly("one", "two");
        assertThat(adapter.submitStringArray("B21DCCN001", "CHAR001", List.of("two", "one")))
                .isEqualTo("AC");
    }

    @Test
    void objectAdapterPreservesProductFieldsAndCanonicalizesSubmission() {
        var judge = mock(NetworkJudge.class);
        when(judge.beginOneOf("B21DCCN001", "OBJ001", OBJECT_PROTOCOLS))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), null,
                        "PRODUCT_Y:Laptop|1000|10|5|0", ProtocolType.WS_OBJECT));
        when(judge.submitForCredentialsOneOf(
                "B21DCCN001", "OBJ001", "Laptop|1000|10|5|1045", OBJECT_PROTOCOLS))
                .thenReturn(Verdict.ACCEPTED);
        var adapter = new SoapObjectServiceAdapter(judge);

        var product = adapter.requestProductY("B21DCCN001", "OBJ001");
        product.setFinalPrice(1045);
        assertThat(adapter.submitProductY("B21DCCN001", "OBJ001", product)).isEqualTo("AC");
        verify(judge).submitForCredentialsOneOf(
                "B21DCCN001", "OBJ001", "Laptop|1000|10|5|1045", OBJECT_PROTOCOLS);
    }
}
