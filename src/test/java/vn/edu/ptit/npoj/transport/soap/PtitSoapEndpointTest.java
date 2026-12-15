package vn.edu.ptit.npoj.transport.soap;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.xml.namespace.QName;
import jakarta.jws.*;
import jakarta.xml.ws.Service;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.application.judge.*;
import vn.edu.ptit.npoj.application.network.*;
import vn.edu.ptit.npoj.config.RemoteProtocolProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.support.NetworkPropertiesFixtures;

class PtitSoapEndpointTest {
    @WebService(name = "SoapDataService", targetNamespace = PtitSoapEndpoint.NS)
    public interface PtitData {
        @WebMethod @WebResult(name = "return")
        List<Integer> getData(@WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode);
        @WebMethod @WebResult(name = "return")
        double getDataDouble(@WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode);
        @WebMethod
        void submitDataInt(@WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode,
                           @WebParam(name = "data") int data);
        @WebMethod
        void submitDataStringArray(@WebParam(name = "studentCode") String studentCode, @WebParam(name = "qCode") String qCode,
                                  @WebParam(name = "data") List<String> data);
    }

    @Test
    void ptitStyleGeneratedClientGetsInputAndSubmitsToLocalJudgeWithoutUpstreamCalls() throws Exception {
        var judge = mock(NetworkJudge.class);
        var protocols = Set.of(ProtocolType.WS_DATA, ProtocolType.SOAP_DATA);
        when(judge.beginOneOf("B23DCCN001", "SUM", protocols)).thenReturn(challenge("1,2,3", ProtocolType.WS_DATA));
        when(judge.beginOneOf("B23DCCN001", "FRACTION", protocols)).thenReturn(challenge("DOUBLE:0.75", ProtocolType.WS_DATA));
        when(judge.submitForCredentialsOneOf(anyString(), anyString(), anyString(), eq(protocols))).thenReturn(Verdict.ACCEPTED);
        int port; try (var socket = new java.net.ServerSocket(0)) { port = socket.getLocalPort(); }
        var server = new SoapServerLifecycle(new RemoteProtocolProperties(true, 0, 0, port),
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(), new SoapDataServiceAdapter(judge),
                mock(MixedSoapServiceAdapter.class), new SoapCharacterServiceAdapter(judge), new SoapObjectServiceAdapter(judge));
        server.start();
        try {
            var wsdl = URI.create("http://127.0.0.1:" + port + "/WS/DataService?wsdl").toURL();
            String xml = new String(wsdl.openStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(xml).contains("http://127.0.0.1:" + port + "/WS/DataService").doesNotContain("36.50.135.242", "0.0.0.0");
            var client = Service.create(wsdl, new QName(PtitSoapEndpoint.NS, "DataService"))
                    .getPort(new QName(PtitSoapEndpoint.NS, "SoapDataServicePort"), PtitData.class);
            assertThat(client.getData("B23DCCN001", "SUM")).containsExactly(1, 2, 3);
            assertThat(client.getDataDouble("B23DCCN001", "FRACTION")).isEqualTo(0.75);
            client.submitDataInt("B23DCCN001", "SUM", 6);
            client.submitDataStringArray("B23DCCN001", "SUM", List.of("10", "11"));
            verify(judge).submitForCredentialsOneOf("B23DCCN001", "SUM", "6", protocols);
            verify(judge).submitForCredentialsOneOf("B23DCCN001", "SUM", "10\u001e11", protocols);
        } finally { server.stop(); }
    }

    @Test
    void everyLegacyDataAndCharacterQuestionUsesItsDeclaredPtitMethodsAndAnswerShape() throws Exception {
        var judge = mock(NetworkJudge.class);
        var endpoint = new PtitSoapEndpoint(new SoapDataServiceAdapter(judge), new SoapCharacterServiceAdapter(judge), new SoapObjectServiceAdapter(judge));
        for (var handler : new LegacyWebServiceQuestionFamily().handlers()) {
            var generated = handler.generate(987L);
            String alias = handler.alias();
            boolean isData = handler.protocolType() == ProtocolType.WS_DATA;
            var protocols = isData ? Set.of(ProtocolType.WS_DATA, ProtocolType.SOAP_DATA)
                    : Set.of(ProtocolType.WS_CHARACTER, ProtocolType.SOAP_CHARACTER);
            when(judge.beginOneOf("B23DCCN001", alias, protocols)).thenReturn(challenge(generated.payload(), handler.protocolType()));
            when(judge.submitForCredentialsOneOf("B23DCCN001", alias, generated.expectedAnswer(), protocols)).thenReturn(Verdict.ACCEPTED);
            String method = switch (alias) {
                case "JNP-1419", "JNP-1420" -> "getDataDouble";
                case "JNP-1421", "JNP-1422" -> "requestCharacter";
                case "JNP-1423", "JNP-1424", "JNP-1425" -> "requestString";
                case "JNP-1426", "JNP-1427", "JNP-1428", "JNP-1429" -> "requestStringArray";
                default -> "getData";
            };
            String submit = switch (alias) {
                case "JNP-961" -> "submitDataString";
                case "JNP-1411" -> "submitDataInt";
                case "JNP-1412", "JNP-1414", "JNP-1415", "JNP-1419", "JNP-1420" -> "submitDataIntArray";
                case "JNP-1413", "JNP-1416", "JNP-1417", "JNP-1418" -> "submitDataStringArray";
                case "JNP-1421", "JNP-1422" -> "submitCharacterCharArray";
                case "JNP-1424", "JNP-1425", "JNP-1426" -> "submitCharacterString";
                default -> "submitCharacterStringArray";
            };
            String service = isData ? "DataService" : "CharacterService";
            assertThat(endpoint.invoke(service, envelope(method, alias, ""))).as(alias).contains("<return>");
            String expected = generated.expectedAnswer();
            List<String> fields = submit.endsWith("IntArray") || submit.endsWith("CharArray")
                    ? expected.equals("[]") ? List.of() : List.of(expected.substring(1, expected.length() - 1).split(","))
                    : submit.endsWith("StringArray") ? List.of(expected.split("\u001e", -1)) : List.of(expected);
            String xml = fields.stream().map(value -> "<data>" + value.replace("&", "&amp;").replace("<", "&lt;") + "</data>")
                    .collect(java.util.stream.Collectors.joining());
            endpoint.invoke(service, envelope(submit, alias, xml));
            verify(judge).submitForCredentialsOneOf("B23DCCN001", alias, expected, protocols);
        }
    }

    @Test
    void exposesEveryWsObjectMethodAndPassesTypedAnswersToTheLocalJudge() throws Exception {
        var judge = mock(NetworkJudge.class);
        var endpoint = new PtitSoapEndpoint(new SoapDataServiceAdapter(judge), new SoapCharacterServiceAdapter(judge), new SoapObjectServiceAdapter(judge));
        var json = JsonMapper.builder().build();
        String[] suffixes = {"ProductY", "Employee", "ListEmployeeY", "ListStudent", "ListOrder", "ListOrderY",
                "ListStudentY", "ListProject", "ListCustomer", "ListCustomerY"};
        String wsdl = endpoint.wsdl("ObjectService", "http://judge.local:2221/WS/ObjectService");
        for (int i = 0; i < suffixes.length; i++) {
            String qCode = "OBJ" + i;
            var generated = WsObjectProfiles.generate("JNP-" + (1431 + i), new SplittableRandom(100 + i));
            when(judge.begin("B23DCCN001", qCode, ProtocolType.WS_OBJECT)).thenReturn(challenge(generated.payload(), ProtocolType.WS_OBJECT));
            assertThat(wsdl).contains("request" + suffixes[i], "submit" + suffixes[i]);
            String response = endpoint.invoke("ObjectService", envelope("request" + suffixes[i], qCode, ""));
            assertThat(response).contains("request" + suffixes[i] + "Response", "<return>").doesNotContain("<data>");
            JsonNode answer = json.readTree(generated.expectedAnswer());
            String data;
            if (answer.isArray()) {
                var xml = new StringBuilder(); for (var row : answer) xml.append("<data>").append(fields(row)).append("</data>");
                data = xml.toString();
            } else data = "<data>" + fields(answer) + "</data>";
            String submitted = endpoint.invoke("ObjectService", envelope("submit" + suffixes[i], qCode, data));
            assertThat(submitted).contains("submit" + suffixes[i] + "Response").doesNotContain("<status>");
            var captor = org.mockito.ArgumentCaptor.forClass(String.class);
            verify(judge).submitForCredentials(eq("B23DCCN001"), eq(qCode), captor.capture(), eq(ProtocolType.WS_OBJECT));
            assertThat(WsObjectProfiles.compare(generated.expectedAnswer(), captor.getValue())).as(suffixes[i]).isEqualTo(Verdict.ACCEPTED);
        }
        assertThatThrownBy(() -> endpoint.invoke("ObjectService", ("<!DOCTYPE x [<!ENTITY e SYSTEM 'file:///etc/passwd'>]>"
                + new String(envelope("requestEmployee", "OBJ1", ""), StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(Exception.class);
    }

    private static NetworkChallenge challenge(String payload, ProtocolType type) { return new NetworkChallenge(UUID.randomUUID(), null, payload, type); }
    private static byte[] envelope(String method, String qCode, String content) {
        return ("<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\"><s:Body><p:" + method
                + " xmlns:p=\"" + PtitSoapEndpoint.NS + "\"><studentCode>B23DCCN001</studentCode><qCode>" + qCode
                + "</qCode>" + content + "</p:" + method + "></s:Body></s:Envelope>").getBytes(StandardCharsets.UTF_8);
    }
    private static String fields(JsonNode object) {
        StringBuilder xml = new StringBuilder();
        for (var field : object.properties()) xml.append('<').append(field.getKey()).append('>')
                .append(field.getValue().asText()).append("</").append(field.getKey()).append('>');
        return xml.toString();
    }
}
