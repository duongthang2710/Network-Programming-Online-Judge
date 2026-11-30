package vn.edu.ptit.npoj.transport;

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
import vn.edu.ptit.npoj.transport.support.TcpObjectReferenceClient;
import vn.edu.ptit.npoj.transport.support.UdpObjectReferenceClient;
import vn.edu.ptit.npoj.transport.tcp.TcpObjectServer;
import vn.edu.ptit.npoj.transport.udp.UdpObjectServer;

class ObjectServersTest {
    @Test
    void tcpUsesVersionedProductContract() throws Exception {
        var judge = mock(NetworkJudge.class);
        var id = UUID.randomUUID();
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_OBJECT))
                .thenReturn(new NetworkChallenge(id, null, "1234|TmV0d29yayBQcm9kdWN0|100.00|15", ProtocolType.TCP_OBJECT));
        var server = new TcpObjectServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge);
        server.start();
        try {
            var result = new TcpObjectReferenceClient().solve("127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY");
            assertThat(result.getPrice()).isEqualTo(85.0);
            verify(judge, timeout(2_000)).submitTcp(id, "1234|TmV0d29yayBQcm9kdWN0|85.00|15", ProtocolType.TCP_OBJECT);
        } finally { server.stop(); }
    }

    @Test
    void udpPrefixesSerializedEmployeeWithRequestId() throws Exception {
        var judge = mock(NetworkJudge.class);
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.UDP_OBJECT))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), "Ab3dE7xY", "EMP1|bkdVWUVOIHZhTiBh|1000.00|2024-01-01", ProtocolType.UDP_OBJECT));
        var server = new UdpObjectServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge);
        server.start();
        try {
            assertThat(new UdpObjectReferenceClient().solve("127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY")).isEqualTo("Ab3dE7xY");
            verify(judge, timeout(2_000)).submitUdp("Ab3dE7xY", "EMP1|Tmd1eWVuIFZhbiBB|1080.00|2024-01-01", ProtocolType.UDP_OBJECT);
        } finally { server.stop(); }
    }
}
