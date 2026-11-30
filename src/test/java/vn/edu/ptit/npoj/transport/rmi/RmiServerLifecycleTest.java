package vn.edu.ptit.npoj.transport.rmi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.rmi.registry.LocateRegistry;
import java.util.UUID;

import RMI.ByteService;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.ApplicationProperties;
import vn.edu.ptit.npoj.config.RemoteProtocolProperties;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.application.mixed.MixedWorkflowCoordinator;

class RmiServerLifecycleTest {
    @Test
    void publishesFixedContractThroughRegistryAndObjectPorts() throws Exception {
        int registryPort = freePort();
        int objectPort = freePort();
        var judge = mock(NetworkJudge.class);
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.RMI_BYTE))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), null, "1,2,3,2,1,2", ProtocolType.RMI_BYTE));
        var lifecycle = new RmiServerLifecycle(
                new RemoteProtocolProperties(true, registryPort, objectPort, 0),
                new ApplicationProperties("test", "1", "127.0.0.1"),
                new RmiByteServiceAdapter(judge),
                new MixedRmiServiceAdapter(mock(MixedWorkflowCoordinator.class))
        );
        lifecycle.start();
        try {
            var service = (ByteService) LocateRegistry.getRegistry("127.0.0.1", registryPort)
                    .lookup(RmiServerLifecycle.BYTE_SERVICE_NAME);
            byte[] values = service.requestData("B21DCCN001", "Ab3dE7xY");
            assertThat(values).containsExactly(1, 2, 3, 2, 1, 2);
            service.submitData("B21DCCN001", "Ab3dE7xY", "2:3".getBytes(StandardCharsets.UTF_8));
            verify(judge, timeout(2_000)).submitForCredentials(
                    "B21DCCN001", "Ab3dE7xY", "2:3", ProtocolType.RMI_BYTE);
        } finally { lifecycle.stop(); }
    }

    private static int freePort() throws Exception {
        try (var socket = new ServerSocket(0)) { return socket.getLocalPort(); }
    }
}
