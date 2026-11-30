package vn.edu.ptit.npoj.transport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.mixed.MixedWorkflowCoordinator;
import vn.edu.ptit.npoj.config.MixedProtocolProperties;
import vn.edu.ptit.npoj.transport.support.NetworkPropertiesFixtures;
import vn.edu.ptit.npoj.transport.tcp.MixedTcpServer;
import vn.edu.ptit.npoj.transport.udp.MixedUdpServer;

class MixedSecondaryServersTest {
    @Test
    void rmiUdpProfileUsesDatagramSecondaryPhase() throws Exception {
        var coordinator = mock(MixedWorkflowCoordinator.class);
        when(coordinator.exchange("Rq3dE7xY", "P12345", "SKU321", "UDP")).thenReturn("SALE908172");
        var server = new MixedUdpServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(),
                new MixedProtocolProperties(0, 0), coordinator);
        server.start();
        try (var socket = new DatagramSocket()) {
            socket.setSoTimeout(2_000);
            byte[] bytes = "Rq3dE7xY;P12345;SKU321".getBytes(StandardCharsets.UTF_8);
            socket.send(new DatagramPacket(bytes, bytes.length, InetAddress.getLoopbackAddress(), server.boundPort()));
            var response = new DatagramPacket(new byte[128], 128); socket.receive(response);
            assertThat(new String(response.getData(), 0, response.getLength(), StandardCharsets.UTF_8)).isEqualTo("SALE908172");
        } finally { server.stop(); }
    }

    @Test
    void rmiTcpProfileUsesLineSecondaryPhase() throws Exception {
        var coordinator = mock(MixedWorkflowCoordinator.class);
        when(coordinator.exchange("Rq3dE7xY", "P12345", "SKU321", "TCP")).thenReturn("SALE908172");
        var server = new MixedTcpServer(NetworkPropertiesFixtures.enabledOnEphemeralPorts(),
                new MixedProtocolProperties(0, 0), coordinator);
        server.start();
        try (var socket = new Socket("127.0.0.1", server.boundPort())) {
            var writer = new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8);
            writer.write("Rq3dE7xY;P12345;SKU321\n"); writer.flush();
            assertThat(new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)).readLine())
                    .isEqualTo("SALE908172");
        } finally { server.stop(); }
    }
}
