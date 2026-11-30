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
import vn.edu.ptit.npoj.transport.support.TcpGzipReferenceClient;

class TcpGzipServerTest {
    @Test
    void exchangesLinesInsideOneGzipMemberPerDirection() throws Exception {
        var judge = mock(NetworkJudge.class);
        var id = UUID.randomUUID();
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_GZIP))
                .thenReturn(new NetworkChallenge(id, null, "10,-4,8,20", ProtocolType.TCP_GZIP));
        var server = new TcpGzipServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge);
        server.start();
        try {
            assertThat(new TcpGzipReferenceClient().solve("127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY")).isEqualTo("34");
            verify(judge, timeout(2_000)).submitTcp(id, "34", ProtocolType.TCP_GZIP);
        } finally { server.stop(); }
    }
}
