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
import vn.edu.ptit.npoj.transport.support.TcpNioReferenceClient;
import vn.edu.ptit.npoj.transport.support.TcpNioClassificationReferenceClient;

class TcpNioServerTest {
    @Test
    void reassemblesBigEndianFramesAcrossSingleByteWrites() throws Exception {
        var judge = mock(NetworkJudge.class);
        var id = UUID.randomUUID();
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_NIO))
                .thenReturn(new NetworkChallenge(id, null, "hello\u001fnetwork\u001fđường-truyền", ProtocolType.TCP_NIO));
        var server = new TcpNioServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge);
        server.start();
        try {
            String joined = "hellonetworkđường-truyền";
            String expected = "len=" + joined.length() + ";checksum=" + joined.chars().sum() % 100_000;
            assertThat(new TcpNioReferenceClient().solve("127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY")).isEqualTo(expected);
            verify(judge, timeout(2_000)).submitTcp(id, expected, ProtocolType.TCP_NIO);
        } finally { server.stop(); }
    }

    @Test
    void supportsTwoFrameClassificationProfile() throws Exception {
        var judge = mock(NetworkJudge.class);
        var id = UUID.randomUUID();
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_NIO))
                .thenReturn(new NetworkChallenge(id, null,
                        "300,op0,OK|301,op1,FAIL\u001f|302,op2,RETRY", ProtocolType.TCP_NIO));
        var server = new TcpNioServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge);
        server.start();
        try {
            String answer = new TcpNioClassificationReferenceClient().solve(
                    "127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY");
            assertThat(answer).isEqualTo("OK=300;FAIL=301;RETRY=302");
            verify(judge, timeout(2_000)).submitTcp(id, answer, ProtocolType.TCP_NIO);
        } finally {
            server.stop();
        }
    }
}
