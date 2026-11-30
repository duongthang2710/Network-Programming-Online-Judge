package vn.edu.ptit.npoj.transport.tcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.support.NetworkPropertiesFixtures;
import vn.edu.ptit.npoj.transport.support.TcpCharacterReferenceClient;
import vn.edu.ptit.npoj.transport.support.TcpDataReferenceClient;

class TcpTypedServersTest {

    @Test
    void dataStreamPreservesTypedIntegerOrder() throws Exception {
        var judge = mock(NetworkJudge.class);
        var id = UUID.randomUUID();
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_DATA))
                .thenReturn(new NetworkChallenge(
                        id, null, "496,342,197,73,-52,124,130,228,238,-147,-329,411",
                        ProtocolType.TCP_DATA
                ));
        var server = new TcpDataServer(
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge
        );
        server.start();
        try {
            String answer = new TcpDataReferenceClient().solve(
                    "127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY"
            );
            assertThat(answer).isEqualTo("-329;496;1711");
            verify(judge, timeout(2_000)).submitTcp(id, answer, ProtocolType.TCP_DATA);
        } finally {
            server.stop();
        }
    }

    @Test
    void characterStreamUsesNewlineDelimitedUtf8() throws Exception {
        var judge = mock(NetworkJudge.class);
        var id = UUID.randomUUID();
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_CHARACTER))
                .thenReturn(new NetworkChallenge(
                        id, null,
                        "Payment Account Account ticket REFUND REFUND customer Payment ticket customer ticket.",
                        ProtocolType.TCP_CHARACTER
                ));
        var server = new TcpCharacterServer(
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge
        );
        server.start();
        try {
            String answer = new TcpCharacterReferenceClient().solve(
                    "127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY"
            );
            assertThat(answer).isEqualTo(
                    "account=2|customer=2|payment=2|refund=2|ticket=3"
            );
            verify(judge, timeout(2_000)).submitTcp(
                    id, answer, ProtocolType.TCP_CHARACTER
            );
        } finally {
            server.stop();
        }
    }
}
