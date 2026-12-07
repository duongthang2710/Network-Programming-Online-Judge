package vn.edu.ptit.npoj.transport.tcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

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

    @Test
    void dataStreamSupportsEveryLegacyTypedShape() throws Exception {
        var judge = mock(NetworkJudge.class);
        when(judge.begin("B21DCCN001", "Pair0001", ProtocolType.TCP_DATA))
                .thenReturn(challenge(ProtocolType.TCP_DATA, "7,9", "JNP-800"));
        when(judge.begin("B21DCCN001", "Caes0001", ProtocolType.TCP_DATA))
                .thenReturn(challenge(ProtocolType.TCP_DATA, "khoor zruog;3", "JNP-914"));
        when(judge.begin("B21DCCN001", "Sing0001", ProtocolType.TCP_DATA))
                .thenReturn(challenge(ProtocolType.TCP_DATA, "42", "JNP-995"));
        when(judge.begin("B21DCCN001", "Hexa0001", ProtocolType.TCP_DATA))
                .thenReturn(challenge(ProtocolType.TCP_DATA, "15226", "JNP-996"));
        when(judge.begin("B21DCCN001", "Blok0001", ProtocolType.TCP_DATA))
                .thenReturn(challenge(ProtocolType.TCP_DATA, "3;1,2,3,4,5", "JNP-1446"));
        when(judge.begin("B21DCCN001", "Prob0001", ProtocolType.TCP_DATA))
                .thenReturn(challenge(ProtocolType.TCP_DATA, "1,2,3,4,5,6,1,6", "JNP-981"));
        when(judge.begin("B21DCCN001", "Stat0001", ProtocolType.TCP_DATA))
                .thenReturn(challenge(ProtocolType.TCP_DATA, "2,4,6,8", "JNP-988"));

        var server = new TcpDataServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge);
        server.start();
        try {
            try (var socket = dataSocket(server.boundPort(), "Pair0001")) {
                assertThat(socket.input().readInt()).isEqualTo(7);
                assertThat(socket.input().readInt()).isEqualTo(9);
                socket.output().writeInt(16);
                socket.output().writeInt(63);
                socket.output().flush();
            }
            try (var socket = dataSocket(server.boundPort(), "Caes0001")) {
                assertThat(socket.input().readUTF()).isEqualTo("khoor zruog");
                assertThat(socket.input().readInt()).isEqualTo(3);
                socket.output().writeUTF("hello world"); socket.output().flush();
            }
            try (var socket = dataSocket(server.boundPort(), "Sing0001")) {
                assertThat(socket.input().readInt()).isEqualTo(42);
                socket.output().writeUTF("101010"); socket.output().flush();
            }
            try (var socket = dataSocket(server.boundPort(), "Hexa0001")) {
                assertThat(socket.input().readInt()).isEqualTo(15226);
                socket.output().writeUTF("11101101111010;3B7A"); socket.output().flush();
            }
            try (var socket = dataSocket(server.boundPort(), "Blok0001")) {
                assertThat(socket.input().readInt()).isEqualTo(3);
                assertThat(socket.input().readUTF()).isEqualTo("1,2,3,4,5");
                socket.output().writeUTF("3,2,1,5,4"); socket.output().flush();
            }
            try (var socket = dataSocket(server.boundPort(), "Prob0001")) {
                assertThat(socket.input().readInt()).isEqualTo(8);
                for (int expected = 1; expected <= 6; expected++) {
                    assertThat(socket.input().readInt()).isEqualTo(expected);
                }
                assertThat(socket.input().readInt()).isEqualTo(1);
                assertThat(socket.input().readInt()).isEqualTo(6);
                for (float value : new float[]{.25f, .125f, .125f, .125f, .125f, .25f}) {
                    socket.output().writeFloat(value);
                }
                socket.output().flush();
            }
            try (var socket = dataSocket(server.boundPort(), "Stat0001")) {
                assertThat(socket.input().readInt()).isEqualTo(4);
                for (int expected : new int[]{2, 4, 6, 8}) {
                    assertThat(socket.input().readInt()).isEqualTo(expected);
                }
                socket.output().writeInt(20);
                socket.output().writeFloat(5.0f);
                socket.output().writeFloat(5.0f);
                socket.output().flush();
            }
            verify(judge, timeout(2_000)).submitTcp(
                    org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("16;63"),
                    org.mockito.ArgumentMatchers.eq(ProtocolType.TCP_DATA));
            verify(judge, timeout(2_000)).submitTcp(
                    org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("hello world"),
                    org.mockito.ArgumentMatchers.eq(ProtocolType.TCP_DATA));
            verify(judge, timeout(2_000)).submitTcp(
                    org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("101010"),
                    org.mockito.ArgumentMatchers.eq(ProtocolType.TCP_DATA));
            verify(judge, timeout(2_000)).submitTcp(
                    org.mockito.ArgumentMatchers.any(),
                    org.mockito.ArgumentMatchers.eq("11101101111010;3B7A"),
                    org.mockito.ArgumentMatchers.eq(ProtocolType.TCP_DATA));
            verify(judge, timeout(2_000)).submitTcp(
                    org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("3,2,1,5,4"),
                    org.mockito.ArgumentMatchers.eq(ProtocolType.TCP_DATA));
            verify(judge, timeout(2_000)).submitTcp(
                    org.mockito.ArgumentMatchers.any(),
                    org.mockito.ArgumentMatchers.eq("0.25,0.125,0.125,0.125,0.125,0.25"),
                    org.mockito.ArgumentMatchers.eq(ProtocolType.TCP_DATA));
            verify(judge, timeout(2_000)).submitTcp(
                    org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("20;5.0;5.0"),
                    org.mockito.ArgumentMatchers.eq(ProtocolType.TCP_DATA));
        } finally {
            server.stop();
        }
    }

    @Test
    void characterStreamSupportsMultipleInputAndOutputLines() throws Exception {
        var judge = mock(NetworkJudge.class);
        when(judge.begin("B21DCCN001", "Inpt0001", ProtocolType.TCP_CHARACTER))
                .thenReturn(challenge(ProtocolType.TCP_CHARACTER, "network;work", "JNP-916"));
        when(judge.begin("B21DCCN001", "Outp0001", ProtocolType.TCP_CHARACTER))
                .thenReturn(challenge(ProtocolType.TCP_CHARACTER,
                        "lap trinh mang may tinh", "JNP-989"));

        var server = new TcpCharacterServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge);
        server.start();
        try {
            try (var socket = new Socket("127.0.0.1", server.boundPort())) {
                var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                var writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                writer.write("B21DCCN001;Inpt0001\n"); writer.flush();
                assertThat(reader.readLine()).isEqualTo("network");
                assertThat(reader.readLine()).isEqualTo("work");
                writer.write("neta\n"); writer.flush();
            }
            try (var socket = new Socket("127.0.0.1", server.boundPort())) {
                var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                var writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                writer.write("B21DCCN001;Outp0001\n"); writer.flush();
                assertThat(reader.readLine()).isEqualTo("lap trinh mang may tinh");
                writer.write("trinh\n4\n"); writer.flush();
            }
            verify(judge, timeout(2_000)).submitTcp(
                    org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("trinh;4"),
                    org.mockito.ArgumentMatchers.eq(ProtocolType.TCP_CHARACTER));
        } finally {
            server.stop();
        }
    }

    private static NetworkChallenge challenge(String payload) {
        return challenge(ProtocolType.TCP_DATA, payload);
    }

    private static NetworkChallenge challenge(ProtocolType protocol, String payload) {
        return new NetworkChallenge(UUID.randomUUID(), null, payload, protocol);
    }

    private static NetworkChallenge challenge(ProtocolType protocol, String payload, String alias) {
        return new NetworkChallenge(UUID.randomUUID(), null, payload, protocol, alias);
    }

    private static DataSocket dataSocket(int port, String qCode) throws Exception {
        var socket = new Socket("127.0.0.1", port);
        var input = new DataInputStream(socket.getInputStream());
        var output = new DataOutputStream(socket.getOutputStream());
        output.writeUTF("B21DCCN001;" + qCode); output.flush();
        return new DataSocket(socket, input, output);
    }

    private record DataSocket(Socket socket, DataInputStream input, DataOutputStream output)
            implements AutoCloseable {
        @Override public void close() throws Exception { socket.close(); }
    }
}
