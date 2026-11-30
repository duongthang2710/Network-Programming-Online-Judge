package vn.edu.ptit.npoj.transport.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.ServerSocket;
import java.net.URI;
import java.util.UUID;

import javax.xml.namespace.QName;

import SOAP.DataService;
import jakarta.xml.ws.Service;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.RemoteProtocolProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.support.NetworkPropertiesFixtures;

class SoapServerLifecycleTest {
    @Test
    void exposesWsdlAndSupportsWsdlCreatedClient() throws Exception {
        int port = freePort();
        var judge = mock(NetworkJudge.class);
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.SOAP_DATA))
                .thenReturn(new NetworkChallenge(UUID.randomUUID(), null, "12,45,88,3,210,50", ProtocolType.SOAP_DATA));
        when(judge.submitForCredentials("B21DCCN001", "Ab3dE7xY", "408", ProtocolType.SOAP_DATA))
                .thenReturn(Verdict.ACCEPTED);
        var lifecycle = new SoapServerLifecycle(
                new RemoteProtocolProperties(true, 0, 0, port),
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(),
                new SoapDataServiceAdapter(judge)
        );
        lifecycle.start();
        try {
            var wsdl = URI.create("http://127.0.0.1:" + port + "/DataService?wsdl").toURL();
            var generatedClient = Service.create(wsdl, new QName(DataService.NAMESPACE, "DataService"))
                    .getPort(new QName(DataService.NAMESPACE, "DataServicePort"), DataService.class);
            var values = generatedClient.getData("B21DCCN001", "Ab3dE7xY");
            assertThat(values).containsExactly(12, 45, 88, 3, 210, 50);
            assertThat(generatedClient.submitDataInt("B21DCCN001", "Ab3dE7xY", values.stream().mapToInt(Integer::intValue).sum()))
                    .isEqualTo("AC");
            verify(judge, timeout(2_000)).submitForCredentials(
                    "B21DCCN001", "Ab3dE7xY", "408", ProtocolType.SOAP_DATA);
        } finally { lifecycle.stop(); }
    }

    private static int freePort() throws Exception {
        try (var socket = new ServerSocket(0)) { return socket.getLocalPort(); }
    }
}
