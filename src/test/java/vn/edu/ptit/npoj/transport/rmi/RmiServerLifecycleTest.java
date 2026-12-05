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
import RMI.CharacterService;
import RMI.DataService;
import RMI.ObjectService;
import RMI.TicketSla;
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
                new ApplicationProperties("test", "1", "127.0.0.1", "36.50.135.242"),
                new RmiByteServiceAdapter(judge),
                new RmiDataServiceAdapter(judge),
                new RmiCharacterServiceAdapter(judge),
                new RmiObjectServiceAdapter(judge),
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
            service.submitData("B21DCCN001", "Ab3dE7xY", new byte[]{65, 3, 66, 2, 67, 1});
            verify(judge, timeout(2_000)).submitForCredentials(
                    "B21DCCN001", "Ab3dE7xY", "65,3,66,2,67,1", ProtocolType.RMI_BYTE);

            when(judge.begin("B21DCCN001", "DataCode", ProtocolType.RMI_DATA))
                    .thenReturn(new NetworkChallenge(UUID.randomUUID(), null,
                            RmiPayloadCodec.INTEGER_ARRAY + "3,8,5", ProtocolType.RMI_DATA));
            var dataService = (DataService) LocateRegistry.getRegistry("127.0.0.1", registryPort)
                    .lookup(RmiServerLifecycle.DATA_SERVICE_NAME);
            assertThat((int[]) dataService.requestData("B21DCCN001", "DataCode")).containsExactly(3, 8, 5);
            dataService.submitData("B21DCCN001", "DataCode", java.util.List.of(2));
            verify(judge, timeout(2_000)).submitForCredentials(
                    "B21DCCN001", "DataCode", "[2]", ProtocolType.RMI_DATA);

            when(judge.begin("B21DCCN001", "CharCode", ProtocolType.RMI_CHARACTER))
                    .thenReturn(new NetworkChallenge(UUID.randomUUID(), null, "Network Judge", ProtocolType.RMI_CHARACTER));
            var characterService = (CharacterService) LocateRegistry.getRegistry("127.0.0.1", registryPort)
                    .lookup(RmiServerLifecycle.CHARACTER_SERVICE_NAME);
            assertThat(characterService.requestCharacter("B21DCCN001", "CharCode")).isEqualTo("Network Judge");
            characterService.submitCharacter("B21DCCN001", "CharCode", "network judge");
            verify(judge, timeout(2_000)).submitForCredentials(
                    "B21DCCN001", "CharCode", "network judge", ProtocolType.RMI_CHARACTER);

            when(judge.begin("B21DCCN001", "ObjectCode", ProtocolType.RMI_OBJECT))
                    .thenReturn(new NetworkChallenge(UUID.randomUUID(), null,
                            RmiObjectPayloads.TICKET_SLA + "T100|HIGH|10|false|",
                            ProtocolType.RMI_OBJECT));
            var objectService = (ObjectService) LocateRegistry.getRegistry("127.0.0.1", registryPort)
                    .lookup(RmiServerLifecycle.OBJECT_SERVICE_NAME);
            var ticket = (TicketSla) objectService.requestObject("B21DCCN001", "ObjectCode");
            assertThat(ticket.getPriority()).isEqualTo("HIGH");
            ticket.setBreached(true); ticket.setAction("ESCALATE_L1");
            objectService.submitObject("B21DCCN001", "ObjectCode", ticket);
            verify(judge, timeout(2_000)).submitForCredentials(
                    "B21DCCN001", "ObjectCode", "T100|HIGH|10|true|ESCALATE_L1",
                    ProtocolType.RMI_OBJECT);
        } finally { lifecycle.stop(); }
    }

    private static int freePort() throws Exception {
        try (var socket = new ServerSocket(0)) { return socket.getLocalPort(); }
    }
}
