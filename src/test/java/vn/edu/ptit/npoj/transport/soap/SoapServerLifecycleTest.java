package vn.edu.ptit.npoj.transport.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.ServerSocket;
import java.net.URI;
import java.util.UUID;

import MIXED.Product;
import javax.xml.namespace.QName;

import SOAP.DataService;
import SOAP.MixedProductService;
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
                new SoapDataServiceAdapter(judge),
                mock(MixedSoapServiceAdapter.class)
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

    @Test
    void exposesMixedProductWsdlAndSupportsSoapUdpPrimaryFlow() throws Exception {
        int port = freePort();
        var mixedService = mock(MixedSoapServiceAdapter.class);
        var product = new Product();
        product.setStudentCode("B21DCCN001");
        product.setQCode("Ab3dE7xY");
        product.setRequestId("Rq3dE7xY");
        product.setProfile("SOAP_UDP");
        product.setId("P12345");
        product.setCode("SKU321");
        product.setDiscountCode("SALE123456");
        when(mixedService.getProduct("B21DCCN001", "Ab3dE7xY")).thenReturn(product);
        when(mixedService.order(org.mockito.ArgumentMatchers.any(Product.class))).thenReturn("SUBMITTED");
        var lifecycle = new SoapServerLifecycle(
                new RemoteProtocolProperties(true, 0, 0, port),
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(),
                mock(SoapDataServiceAdapter.class),
                mixedService
        );
        lifecycle.start();
        try {
            var wsdl = URI.create("http://127.0.0.1:" + port + "/MixedProductService?wsdl").toURL();
            var client = Service.create(wsdl,
                    new QName(MixedProductService.NAMESPACE, "MixedProductService"))
                    .getPort(new QName(MixedProductService.NAMESPACE, "MixedProductServicePort"),
                            MixedProductService.class);

            var received = client.getProduct("B21DCCN001", "Ab3dE7xY");
            assertThat(received.getRequestId()).isEqualTo("Rq3dE7xY");
            assertThat(received.getProfile()).isEqualTo("SOAP_UDP");
            received.setDiscount(21);
            assertThat(client.order(received)).isEqualTo("SUBMITTED");

            var captor = org.mockito.ArgumentCaptor.forClass(Product.class);
            verify(mixedService, timeout(2_000)).order(captor.capture());
            assertThat(captor.getValue().getDiscount()).isEqualTo(21);
            assertThat(captor.getValue().getRequestId()).isEqualTo("Rq3dE7xY");
        } finally { lifecycle.stop(); }
    }

    private static int freePort() throws Exception {
        try (var socket = new ServerSocket(0)) { return socket.getLocalPort(); }
    }
}
