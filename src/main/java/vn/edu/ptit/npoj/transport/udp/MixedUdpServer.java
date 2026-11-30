package vn.edu.ptit.npoj.transport.udp;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.mixed.MixedWorkflowCoordinator;
import vn.edu.ptit.npoj.config.MixedProtocolProperties;
import vn.edu.ptit.npoj.config.NetworkProperties;

@Component
public class MixedUdpServer extends AbstractManagedUdpServer {
    private final MixedWorkflowCoordinator coordinator;
    public MixedUdpServer(NetworkProperties network, MixedProtocolProperties mixed,
                          MixedWorkflowCoordinator coordinator) {
        super(network, mixed.udpPort(), "mixed-udp"); this.coordinator = coordinator;
    }
    protected void handle(byte[] payload, InetSocketAddress remote) throws Exception {
        String[] fields = new String(payload, StandardCharsets.UTF_8).trim().split(";", -1);
        if (fields.length != 3) throw new IllegalArgumentException("Expected requestId;id;code");
        send(coordinator.exchange(fields[0], fields[1], fields[2], "UDP").getBytes(StandardCharsets.UTF_8), remote);
    }
}
