package vn.edu.ptit.npoj.transport.tcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;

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

    @Test
    void dataStreamSupportsDoubleTelemetryProfile() throws Exception {
        var judge = mock(NetworkJudge.class);
        var id = UUID.randomUUID();
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_DATA))
                .thenReturn(new NetworkChallenge(id, null,
                        TcpDataServer.DOUBLE_PAYLOAD_PREFIX + "10.00,20.00,30.00,40.00",
                        ProtocolType.TCP_DATA));
        var server = new TcpDataServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge);
        server.start();
        try (var socket = new Socket("127.0.0.1", server.boundPort())) {
            var input = new DataInputStream(socket.getInputStream());
            var output = new DataOutputStream(socket.getOutputStream());
            output.writeUTF("B21DCCN001;Ab3dE7xY");
            output.flush();
            assertThat(input.readInt()).isEqualTo(4);
            assertThat(new double[]{input.readDouble(), input.readDouble(), input.readDouble(), input.readDouble()})
                    .containsExactly(10.0, 20.0, 30.0, 40.0);
            output.writeUTF("25.00;40.00;2");
            output.flush();
            verify(judge, timeout(2_000)).submitTcp(id, "25.00;40.00;2", ProtocolType.TCP_DATA);
        } finally {
            server.stop();
        }
    }

    @Test
    void dataStreamSupportsStructuredRevenueRecords() throws Exception {
        var judge = mock(NetworkJudge.class);
        var id = UUID.randomUUID();
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.TCP_DATA))
                .thenReturn(new NetworkChallenge(id, null,
                        TcpDataServer.RECORD_PAYLOAD_PREFIX + "BOOK,120.50,3|GAME,50.00,2",
                        ProtocolType.TCP_DATA));
        var server = new TcpDataServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge);
        server.start();
        try (var socket = new Socket("127.0.0.1", server.boundPort())) {
            var input = new DataInputStream(socket.getInputStream());
            var output = new DataOutputStream(socket.getOutputStream());
            output.writeUTF("B21DCCN001;Ab3dE7xY");
            output.flush();
            assertThat(input.readInt()).isEqualTo(2);
            assertThat(input.readUTF()).isEqualTo("BOOK");
            assertThat(input.readDouble()).isEqualTo(120.50);
            assertThat(input.readInt()).isEqualTo(3);
            assertThat(input.readUTF()).isEqualTo("GAME");
            assertThat(input.readDouble()).isEqualTo(50.00);
            assertThat(input.readInt()).isEqualTo(2);
            output.writeUTF("category=BOOK;total=461.50;records=2");
            output.flush();
            verify(judge, timeout(2_000)).submitTcp(
                    id, "category=BOOK;total=461.50;records=2", ProtocolType.TCP_DATA);
        } finally {
            server.stop();
        }
    }
}
