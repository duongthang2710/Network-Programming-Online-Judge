package vn.edu.ptit.npoj.transport.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.ServerSocket;
import java.net.URI;
import java.util.List;
import java.util.UUID;

import MIXED.Product;
import javax.xml.namespace.QName;

import SOAP.DataService;
import SOAP.CharacterService;
import SOAP.Customer;
import SOAP.MixedProductService;
import SOAP.ObjectService;
import SOAP.ProductY;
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
        when(judge.submitForCredentials("B21DCCN001", "Ab3dE7xY",
                "primeCount=2;checksum=154", ProtocolType.SOAP_DATA))
                .thenReturn(Verdict.ACCEPTED);
        var lifecycle = new SoapServerLifecycle(
                new RemoteProtocolProperties(true, 0, 0, port),
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(),
                new SoapDataServiceAdapter(judge),
                mock(MixedSoapServiceAdapter.class),
                mock(SoapCharacterServiceAdapter.class),
                mock(SoapObjectServiceAdapter.class)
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
            assertThat(generatedClient.submitDataString(
                    "B21DCCN001", "Ab3dE7xY", "primeCount=2;checksum=154"))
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
                mixedService,
                mock(SoapCharacterServiceAdapter.class),
                mock(SoapObjectServiceAdapter.class)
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

    @Test
    void exposesCharacterWsdlForScalarAndArrayOperations() throws Exception {
        int port = freePort();
        var characterService = mock(SoapCharacterServiceAdapter.class);
        when(characterService.requestString("B21DCCN001", "CHAR001")).thenReturn("HelloWorld");
        when(characterService.requestStringArray("B21DCCN001", "CHAR002"))
                .thenReturn(List.of("INFO first", "ERROR second"));
        when(characterService.submitString("B21DCCN001", "CHAR001", "dlroWolleH"))
                .thenReturn("AC");
        var lifecycle = new SoapServerLifecycle(
                new RemoteProtocolProperties(true, 0, 0, port),
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(),
                mock(SoapDataServiceAdapter.class), mock(MixedSoapServiceAdapter.class),
                characterService, mock(SoapObjectServiceAdapter.class));
        lifecycle.start();
        try {
            var wsdl = URI.create("http://127.0.0.1:" + port + "/CharacterService?wsdl").toURL();
            var client = Service.create(wsdl,
                    new QName(CharacterService.NAMESPACE, "CharacterService"))
                    .getPort(new QName(CharacterService.NAMESPACE, "CharacterServicePort"),
                            CharacterService.class);

            assertThat(client.requestString("B21DCCN001", "CHAR001")).isEqualTo("HelloWorld");
            assertThat(client.requestStringArray("B21DCCN001", "CHAR002"))
                    .containsExactly("INFO first", "ERROR second");
            assertThat(client.submitString("B21DCCN001", "CHAR001", "dlroWolleH"))
                    .isEqualTo("AC");
        } finally { lifecycle.stop(); }
    }

    @Test
    void exposesObjectWsdlForProductAndCustomerOperations() throws Exception {
        int port = freePort();
        var objectService = mock(SoapObjectServiceAdapter.class);
        var product = new ProductY();
        product.setName("Laptop"); product.setPrice(1000); product.setTaxRate(10);
        product.setDiscount(5); product.setFinalPrice(0);
        var customer = new Customer();
        customer.setCustomerId("HC700"); customer.setPurchaseCount(8); customer.setTotalSpent(9000);
        when(objectService.requestProductY("B21DCCN001", "OBJ001")).thenReturn(product);
        when(objectService.requestListCustomer("B21DCCN001", "OBJ002"))
                .thenReturn(List.of(customer));
        when(objectService.submitProductY(org.mockito.ArgumentMatchers.eq("B21DCCN001"),
                org.mockito.ArgumentMatchers.eq("OBJ001"),
                org.mockito.ArgumentMatchers.any(ProductY.class))).thenReturn("AC");
        var lifecycle = new SoapServerLifecycle(
                new RemoteProtocolProperties(true, 0, 0, port),
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(),
                mock(SoapDataServiceAdapter.class), mock(MixedSoapServiceAdapter.class),
                mock(SoapCharacterServiceAdapter.class), objectService);
        lifecycle.start();
        try {
            var wsdl = URI.create("http://127.0.0.1:" + port + "/ObjectService?wsdl").toURL();
            var client = Service.create(wsdl, new QName(ObjectService.NAMESPACE, "ObjectService"))
                    .getPort(new QName(ObjectService.NAMESPACE, "ObjectServicePort"),
                            ObjectService.class);

            ProductY received = client.requestProductY("B21DCCN001", "OBJ001");
            assertThat(received.getName()).isEqualTo("Laptop");
            assertThat(received.getPrice()).isEqualTo(1000);
            received.setFinalPrice(1045);
            assertThat(client.submitProductY("B21DCCN001", "OBJ001", received)).isEqualTo("AC");
            assertThat(client.requestListCustomer("B21DCCN001", "OBJ002"))
                    .singleElement().satisfies(value -> {
                        assertThat(value.getCustomerId()).isEqualTo("HC700");
                        assertThat(value.getTotalSpent()).isEqualTo(9000);
                    });
        } finally { lifecycle.stop(); }
    }

    private static int freePort() throws Exception {
        try (var socket = new ServerSocket(0)) { return socket.getLocalPort(); }
    }
}
