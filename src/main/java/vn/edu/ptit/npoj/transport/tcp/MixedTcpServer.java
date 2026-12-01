package vn.edu.ptit.npoj.transport.tcp;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.mixed.MixedWorkflowCoordinator;
import vn.edu.ptit.npoj.config.MixedProtocolProperties;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.transport.common.TransportIo;

@Component
public class MixedTcpServer extends AbstractManagedTcpServer {
    private final MixedWorkflowCoordinator coordinator;
    public MixedTcpServer(NetworkProperties network, MixedProtocolProperties mixed,
                          MixedWorkflowCoordinator coordinator) {
        super(network, mixed.tcpPort(), "mixed-tcp"); this.coordinator = coordinator;
    }
    protected void handle(Socket socket) throws Exception {
        var reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        var writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        String[] fields = TransportIo.readLineLimited(reader, properties().maxInboundBytes())
                .split(";", -1);
        if (fields.length != 3) throw new IllegalArgumentException("Expected requestId;id;code");
        writer.write(coordinator.exchange(fields[0], fields[1], fields[2], "TCP"));
        writer.newLine(); writer.flush();
    }
}
