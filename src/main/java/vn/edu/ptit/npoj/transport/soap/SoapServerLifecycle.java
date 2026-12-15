package vn.edu.ptit.npoj.transport.soap;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import MIXED.Product;
import SOAP.Customer;
import SOAP.ProductY;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.config.RemoteProtocolProperties;

@Component
public class SoapServerLifecycle implements SmartLifecycle {
    private static final String SOAP_NS = "http://schemas.xmlsoap.org/soap/envelope/";
    private static final String SERVICE_NS = SOAP.DataService.NAMESPACE;
    private static final String MIXED_SERVICE_NS = SOAP.MixedProductService.NAMESPACE;
    private static final String CHARACTER_SERVICE_NS = SOAP.CharacterService.NAMESPACE;
    private static final String OBJECT_SERVICE_NS = SOAP.ObjectService.NAMESPACE;
    private final RemoteProtocolProperties remoteProperties;
    private final NetworkProperties networkProperties;
    private final SoapDataServiceAdapter service;
    private final MixedSoapServiceAdapter mixedService;
    private final SoapCharacterServiceAdapter characterService;
    private final SoapObjectServiceAdapter objectService;
    private final AtomicBoolean running = new AtomicBoolean();
    private HttpServer server;
    private ExecutorService executor;

    public SoapServerLifecycle(RemoteProtocolProperties remoteProperties,
                               NetworkProperties networkProperties,
                               SoapDataServiceAdapter service,
                               MixedSoapServiceAdapter mixedService,
                               SoapCharacterServiceAdapter characterService,
                               SoapObjectServiceAdapter objectService) {
        this.remoteProperties = remoteProperties;
        this.networkProperties = networkProperties;
        this.service = service;
        this.mixedService = mixedService;
        this.characterService = characterService;
        this.objectService = objectService;
    }

    @Override
    public synchronized void start() {
        if (!remoteProperties.enabled() || running.get()) return;
        try {
            server = HttpServer.create(new InetSocketAddress(
                    networkProperties.bindAddress(), remoteProperties.soapPort()), 50);
            executor = Executors.newVirtualThreadPerTaskExecutor();
            server.setExecutor(executor);
            server.createContext("/DataService", this::handle);
            server.createContext("/MixedProductService", this::handleMixed);
            server.createContext("/CharacterService", this::handleCharacter);
            server.createContext("/ObjectService", this::handleObject);
            var ptit = new PtitSoapEndpoint(service, characterService, objectService);
            server.createContext("/WS/DataService", exchange -> handleService(exchange,
                    () -> ptit.wsdl("DataService", publicAddress(exchange)),
                    request -> ptit.invoke("DataService", request)));
            server.createContext("/WS/CharacterService", exchange -> handleService(exchange,
                    () -> ptit.wsdl("CharacterService", publicAddress(exchange)),
                    request -> ptit.invoke("CharacterService", request)));
            server.createContext("/WS/ObjectService", exchange -> handleService(exchange,
                    () -> ptit.wsdl("ObjectService", publicAddress(exchange)),
                    request -> ptit.invoke("ObjectService", request)));
            server.start();
            running.set(true);
        } catch (IOException exception) {
            stop();
            throw new IllegalStateException("Cannot start SOAP server", exception);
        }
    }

    private void handleCharacter(HttpExchange exchange) throws IOException {
        handleService(exchange, this::characterWsdl, this::invokeCharacter);
    }

    private String publicAddress(HttpExchange exchange) {
        // Use the requested authority so a fetched WSDL never advertises the bind address 0.0.0.0.
        String authority = exchange.getRequestHeaders().getFirst("Host");
        if (authority == null || !authority.matches("[A-Za-z0-9.\\-\\[\\]:]+")) {
            throw new IllegalArgumentException("Invalid SOAP host");
        }
        return "http://" + authority + exchange.getRequestURI().getPath();
    }

    private void handleObject(HttpExchange exchange) throws IOException {
        handleService(exchange, this::objectWsdl, this::invokeObject);
    }

    private void handleService(HttpExchange exchange, java.util.function.Supplier<String> wsdl,
                               SoapInvoker invoker) throws IOException {
        try {
            if ("GET".equals(exchange.getRequestMethod())
                    && "wsdl".equalsIgnoreCase(exchange.getRequestURI().getRawQuery())) {
                respond(exchange, 200, "text/xml; charset=utf-8", wsdl.get());
            } else if (!"POST".equals(exchange.getRequestMethod())) {
                respond(exchange, 405, "text/plain; charset=utf-8", "Method not allowed");
            } else {
                byte[] request = exchange.getRequestBody().readNBytes(
                        networkProperties.maxInboundBytes() + 1);
                if (request.length > networkProperties.maxInboundBytes()) {
                    respond(exchange, 413, "text/plain; charset=utf-8", "SOAP request too large");
                } else {
                    respond(exchange, 200, "text/xml; charset=utf-8", invoker.invoke(request));
                }
            }
        } catch (Exception exception) {
            if (exchange.getResponseCode() == -1) {
                respond(exchange, 500, "text/xml; charset=utf-8", fault("Invalid SOAP request"));
            }
        } finally {
            exchange.close();
        }
    }

    @FunctionalInterface
    private interface SoapInvoker { String invoke(byte[] request) throws Exception; }

    private void handleMixed(HttpExchange exchange) throws IOException {
        try {
            if ("GET".equals(exchange.getRequestMethod())
                    && "wsdl".equalsIgnoreCase(exchange.getRequestURI().getRawQuery())) {
                respond(exchange, 200, "text/xml; charset=utf-8", mixedWsdl());
            } else if (!"POST".equals(exchange.getRequestMethod())) {
                respond(exchange, 405, "text/plain; charset=utf-8", "Method not allowed");
            } else {
                byte[] request = exchange.getRequestBody().readNBytes(
                        networkProperties.maxInboundBytes() + 1);
                if (request.length > networkProperties.maxInboundBytes()) {
                    respond(exchange, 413, "text/plain; charset=utf-8", "SOAP request too large");
                } else {
                    respond(exchange, 200, "text/xml; charset=utf-8", invokeMixed(request));
                }
            }
        } catch (Exception exception) {
            if (exchange.getResponseCode() == -1) {
                respond(exchange, 500, "text/xml; charset=utf-8", fault("Invalid SOAP request"));
            }
        } finally {
            exchange.close();
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            if ("GET".equals(exchange.getRequestMethod())
                    && "wsdl".equalsIgnoreCase(exchange.getRequestURI().getRawQuery())) {
                respond(exchange, 200, "text/xml; charset=utf-8", wsdl());
            } else if (!"POST".equals(exchange.getRequestMethod())) {
                respond(exchange, 405, "text/plain; charset=utf-8", "Method not allowed");
            } else {
                byte[] request = exchange.getRequestBody().readNBytes(
                        networkProperties.maxInboundBytes() + 1);
                if (request.length > networkProperties.maxInboundBytes()) {
                    respond(exchange, 413, "text/plain; charset=utf-8", "SOAP request too large");
                } else {
                    respond(exchange, 200, "text/xml; charset=utf-8", invoke(request));
                }
            }
        } catch (Exception exception) {
            if (exchange.getResponseCode() == -1) {
                respond(exchange, 500, "text/xml; charset=utf-8", fault("Invalid SOAP request"));
            }
        } finally {
            exchange.close();
        }
    }

    private String invoke(byte[] request) throws Exception {
        Element operation = operation(request);
        String studentCode = text(operation, "studentCode");
        String qCode = text(operation, "qCode");
        return switch (operation.getLocalName()) {
            case "getDataDouble" -> envelope(response(SERVICE_NS, "getDataDouble",
                    element("data", Double.toString(service.getDataDouble(studentCode, qCode)))));
            case "getData" -> envelope("<ns:getDataResponse xmlns:ns=\"" + SERVICE_NS + "\">"
                    + service.getData(studentCode, qCode).stream()
                    .map(value -> "<data>" + value + "</data>")
                    .collect(java.util.stream.Collectors.joining())
                    + "</ns:getDataResponse>");
            case "submitDataInt" -> envelope("<ns:submitDataIntResponse xmlns:ns=\""
                    + SERVICE_NS + "\"><status>" + service.submitDataInt(studentCode, qCode,
                    Integer.parseInt(text(operation, "sum")))
                    + "</status></ns:submitDataIntResponse>");
            case "submitDataString" -> envelope(statusResponse(SERVICE_NS, "submitDataString",
                    service.submitDataString(studentCode, qCode, text(operation, "data"))));
            case "submitDataStringArray" -> envelope(statusResponse(
                    SERVICE_NS, "submitDataStringArray", service.submitDataStringArray(
                            studentCode, qCode, texts(operation, "data"))));
            case "submitDataIntArray" -> envelope(statusResponse(
                    SERVICE_NS, "submitDataIntArray", service.submitDataIntArray(
                            studentCode, qCode, texts(operation, "data").stream()
                                    .map(Integer::valueOf).toList())));
            default -> throw new IllegalArgumentException("Unknown SOAP operation");
        };
    }

    private String invokeMixed(byte[] request) throws Exception {
        Element operation = operation(request);
        return switch (operation.getLocalName()) {
            case "getProduct" -> envelope("<ns:getProductResponse xmlns:ns=\"" + MIXED_SERVICE_NS
                    + "\"><product>" + productXml(mixedService.getProduct(
                    text(operation, "studentCode"), text(operation, "qCode")))
                    + "</product></ns:getProductResponse>");
            case "order" -> envelope("<ns:orderResponse xmlns:ns=\"" + MIXED_SERVICE_NS
                    + "\"><status>" + xml(mixedService.order(product(operation)))
                    + "</status></ns:orderResponse>");
            default -> throw new IllegalArgumentException("Unknown SOAP operation");
        };
    }

    private String invokeCharacter(byte[] request) throws Exception {
        Element operation = operation(request);
        String studentCode = text(operation, "studentCode");
        String qCode = text(operation, "qCode");
        return switch (operation.getLocalName()) {
            case "requestString" -> envelope(response(CHARACTER_SERVICE_NS, "requestString",
                    element("data", characterService.requestString(studentCode, qCode))));
            case "requestStringArray" -> envelope(response(CHARACTER_SERVICE_NS,
                    "requestStringArray", elements("data",
                            characterService.requestStringArray(studentCode, qCode))));
            case "requestCharacter" -> envelope(response(CHARACTER_SERVICE_NS,
                    "requestCharacter", elements("data",
                            characterService.requestCharacter(studentCode, qCode))));
            case "submitString" -> envelope(statusResponse(CHARACTER_SERVICE_NS, "submitString",
                    characterService.submitString(studentCode, qCode, text(operation, "data"))));
            case "submitStringArray" -> envelope(statusResponse(CHARACTER_SERVICE_NS,
                    "submitStringArray", characterService.submitStringArray(
                            studentCode, qCode, texts(operation, "data"))));
            case "submitCharacterCharArray" -> envelope(statusResponse(CHARACTER_SERVICE_NS,
                    "submitCharacterCharArray", characterService.submitCharacterCharArray(
                            studentCode, qCode, texts(operation, "data").stream()
                                    .map(Integer::valueOf).toList())));
            default -> throw new IllegalArgumentException("Unknown SOAP character operation");
        };
    }

    private String invokeObject(byte[] request) throws Exception {
        Element operation = operation(request);
        String studentCode = text(operation, "studentCode");
        String qCode = text(operation, "qCode");
        return switch (operation.getLocalName()) {
            case "requestProductY" -> envelope(response(OBJECT_SERVICE_NS, "requestProductY",
                    "<data>" + productYXml(objectService.requestProductY(studentCode, qCode))
                            + "</data>"));
            case "submitProductY" -> envelope(statusResponse(OBJECT_SERVICE_NS, "submitProductY",
                    objectService.submitProductY(studentCode, qCode, productY(child(operation, "data")))));
            case "requestListCustomer" -> envelope(response(OBJECT_SERVICE_NS,
                    "requestListCustomer", objectService.requestListCustomer(studentCode, qCode)
                            .stream().map(value -> "<data>" + customerXml(value) + "</data>")
                            .collect(java.util.stream.Collectors.joining())));
            case "submitListCustomer" -> envelope(statusResponse(OBJECT_SERVICE_NS,
                    "submitListCustomer", objectService.submitListCustomer(studentCode, qCode,
                            children(operation, "data").stream().map(SoapServerLifecycle::customer)
                                    .toList())));
            default -> throw new IllegalArgumentException("Unknown SOAP object operation");
        };
    }

    private static Element operation(byte[] request) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var document = factory.newDocumentBuilder()
                .parse(new java.io.ByteArrayInputStream(request));
        Element body = (Element) document.getElementsByTagNameNS(SOAP_NS, "Body").item(0);
        return firstElement(body);
    }

    private static Product product(Element operation) {
        var product = new Product();
        product.setStudentCode(text(operation, "studentCode"));
        product.setQCode(text(operation, "qCode"));
        product.setRequestId(text(operation, "requestId"));
        product.setProfile(text(operation, "profile"));
        product.setId(text(operation, "id"));
        product.setCode(text(operation, "code"));
        product.setDiscountCode(text(operation, "discountCode"));
        product.setDiscount(Integer.parseInt(text(operation, "discount")));
        return product;
    }

    private static String productXml(Product product) {
        return element("studentCode", product.getStudentCode())
                + element("qCode", product.getQCode())
                + element("requestId", product.getRequestId())
                + element("profile", product.getProfile())
                + element("id", product.getId())
                + element("code", product.getCode())
                + element("discountCode", product.getDiscountCode())
                + element("discount", Integer.toString(product.getDiscount()));
    }

    private static ProductY productY(Element element) {
        var value = new ProductY();
        value.setName(optionalText(element, "name"));
        value.setPrice(Double.parseDouble(text(element, "price")));
        value.setTaxRate(Double.parseDouble(text(element, "taxRate")));
        value.setDiscount(Double.parseDouble(text(element, "discount")));
        value.setFinalPrice(Double.parseDouble(text(element, "finalPrice")));
        return value;
    }

    private static String productYXml(ProductY value) {
        return element("name", value.getName())
                + element("price", Double.toString(value.getPrice()))
                + element("taxRate", Double.toString(value.getTaxRate()))
                + element("discount", Double.toString(value.getDiscount()))
                + element("finalPrice", Double.toString(value.getFinalPrice()));
    }

    private static Customer customer(Element element) {
        var value = new Customer();
        value.setCustomerId(text(element, "customerId"));
        value.setPurchaseCount(Integer.parseInt(text(element, "purchaseCount")));
        value.setTotalSpent(Double.parseDouble(text(element, "totalSpent")));
        return value;
    }

    private static String customerXml(Customer value) {
        return element("customerId", value.getCustomerId())
                + element("purchaseCount", Integer.toString(value.getPurchaseCount()))
                + element("totalSpent", Double.toString(value.getTotalSpent()));
    }

    private static String response(String namespace, String operation, String content) {
        return "<ns:" + operation + "Response xmlns:ns=\"" + namespace + "\">"
                + content + "</ns:" + operation + "Response>";
    }

    private static String statusResponse(String namespace, String operation, String status) {
        return response(namespace, operation, element("status", status));
    }

    private static String elements(String name, java.util.Collection<?> values) {
        return values.stream().map(value -> element(name, value.toString()))
                .collect(java.util.stream.Collectors.joining());
    }

    private static String element(String name, String value) {
        return "<" + name + ">" + xml(value) + "</" + name + ">";
    }

    private static String xml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }

    private static Element firstElement(Element parent) {
        if (parent == null) throw new IllegalArgumentException("SOAP body is missing");
        for (var node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element) return element;
        }
        throw new IllegalArgumentException("SOAP body is empty");
    }

    private static String text(Element parent, String name) {
        var nodes = parent.getElementsByTagNameNS("*", name);
        if (nodes.getLength() != 1) throw new IllegalArgumentException("Missing " + name);
        return nodes.item(0).getTextContent();
    }

    private static String optionalText(Element parent, String name) {
        var nodes = parent.getElementsByTagNameNS("*", name);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent();
    }

    private static java.util.List<String> texts(Element parent, String name) {
        var nodes = parent.getElementsByTagNameNS("*", name);
        return java.util.stream.IntStream.range(0, nodes.getLength())
                .mapToObj(index -> nodes.item(index).getTextContent()).toList();
    }

    private static Element child(Element parent, String name) {
        var nodes = parent.getElementsByTagNameNS("*", name);
        if (nodes.getLength() != 1 || !(nodes.item(0) instanceof Element element)) {
            throw new IllegalArgumentException("Missing " + name);
        }
        return element;
    }

    private static java.util.List<Element> children(Element parent, String name) {
        var nodes = parent.getElementsByTagNameNS("*", name);
        return java.util.stream.IntStream.range(0, nodes.getLength())
                .mapToObj(nodes::item).filter(Element.class::isInstance)
                .map(Element.class::cast).toList();
    }

    private String wsdl() {
        String address = "http://" + networkProperties.bindAddress() + ":"
                + remoteProperties.soapPort() + "/DataService";
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <wsdl:definitions xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:xsd="http://www.w3.org/2001/XMLSchema" xmlns:tns="http://soap.npoj.ptit.edu.vn/" targetNamespace="http://soap.npoj.ptit.edu.vn/" name="DataService">
                  <wsdl:types><xsd:schema targetNamespace="http://soap.npoj.ptit.edu.vn/" elementFormDefault="unqualified">
                    <xsd:element name="getData"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="getDataResponse"><xsd:complexType><xsd:sequence><xsd:element name="data" type="xsd:int" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="getDataDouble"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="getDataDoubleResponse"><xsd:complexType><xsd:sequence><xsd:element name="data" type="xsd:double"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitDataInt"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="sum" type="xsd:int"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitDataIntResponse"><xsd:complexType><xsd:sequence><xsd:element name="status" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:complexType name="StatusResponse"><xsd:sequence><xsd:element name="status" type="xsd:string"/></xsd:sequence></xsd:complexType>
                    <xsd:element name="submitDataString"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="data" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element><xsd:element name="submitDataStringResponse" type="tns:StatusResponse"/>
                    <xsd:element name="submitDataStringArray"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="data" type="xsd:string" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element><xsd:element name="submitDataStringArrayResponse" type="tns:StatusResponse"/>
                    <xsd:element name="submitDataIntArray"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="data" type="xsd:int" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element><xsd:element name="submitDataIntArrayResponse" type="tns:StatusResponse"/>
                  </xsd:schema></wsdl:types>
                  <wsdl:message name="getData"><wsdl:part name="parameters" element="tns:getData"/></wsdl:message><wsdl:message name="getDataResponse"><wsdl:part name="parameters" element="tns:getDataResponse"/></wsdl:message>
                  <wsdl:message name="submitDataInt"><wsdl:part name="parameters" element="tns:submitDataInt"/></wsdl:message><wsdl:message name="submitDataIntResponse"><wsdl:part name="parameters" element="tns:submitDataIntResponse"/></wsdl:message>
                  %s
                  <wsdl:portType name="DataService">%s</wsdl:portType>
                  <wsdl:binding name="DataServicePortBinding" type="tns:DataService"><soap:binding transport="http://schemas.xmlsoap.org/soap/http" style="document"/>%s</wsdl:binding>
                  <wsdl:service name="DataService"><wsdl:port name="DataServicePort" binding="tns:DataServicePortBinding"><soap:address location="%s"/></wsdl:port></wsdl:service>
                </wsdl:definitions>
                """.formatted(
                wsdlMessages("getDataDouble", "submitDataString", "submitDataStringArray", "submitDataIntArray"),
                wsdlOperations("getData", "getDataDouble", "submitDataInt", "submitDataString",
                        "submitDataStringArray", "submitDataIntArray"),
                wsdlBindings("getData", "getDataDouble", "submitDataInt", "submitDataString",
                        "submitDataStringArray", "submitDataIntArray"), address);
    }

    private String characterWsdl() {
        String address = "http://" + networkProperties.bindAddress() + ":"
                + remoteProperties.soapPort() + "/CharacterService";
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <wsdl:definitions xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:xsd="http://www.w3.org/2001/XMLSchema" xmlns:tns="http://soap.npoj.ptit.edu.vn/character/" targetNamespace="http://soap.npoj.ptit.edu.vn/character/" name="CharacterService">
                  <wsdl:types><xsd:schema targetNamespace="http://soap.npoj.ptit.edu.vn/character/" elementFormDefault="unqualified">
                    <xsd:element name="requestString"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="requestStringResponse"><xsd:complexType><xsd:sequence><xsd:element name="data" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="requestStringArray"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="requestStringArrayResponse"><xsd:complexType><xsd:sequence><xsd:element name="data" type="xsd:string" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="requestCharacter"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="requestCharacterResponse"><xsd:complexType><xsd:sequence><xsd:element name="data" type="xsd:int" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitString"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="data" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitStringArray"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="data" type="xsd:string" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitCharacterCharArray"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="data" type="xsd:int" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitStringResponse" type="tns:StatusResponse"/><xsd:element name="submitStringArrayResponse" type="tns:StatusResponse"/><xsd:element name="submitCharacterCharArrayResponse" type="tns:StatusResponse"/>
                    <xsd:complexType name="StatusResponse"><xsd:sequence><xsd:element name="status" type="xsd:string"/></xsd:sequence></xsd:complexType>
                  </xsd:schema></wsdl:types>
                  %s
                  <wsdl:portType name="CharacterService">%s</wsdl:portType>
                  <wsdl:binding name="CharacterServicePortBinding" type="tns:CharacterService"><soap:binding transport="http://schemas.xmlsoap.org/soap/http" style="document"/>%s</wsdl:binding>
                  <wsdl:service name="CharacterService"><wsdl:port name="CharacterServicePort" binding="tns:CharacterServicePortBinding"><soap:address location="%s"/></wsdl:port></wsdl:service>
                </wsdl:definitions>
                """.formatted(
                wsdlMessages("requestString", "requestStringArray", "requestCharacter",
                        "submitString", "submitStringArray", "submitCharacterCharArray"),
                wsdlOperations("requestString", "requestStringArray", "requestCharacter",
                        "submitString", "submitStringArray", "submitCharacterCharArray"),
                wsdlBindings("requestString", "requestStringArray", "requestCharacter",
                        "submitString", "submitStringArray", "submitCharacterCharArray"), address);
    }

    private String objectWsdl() {
        String address = "http://" + networkProperties.bindAddress() + ":"
                + remoteProperties.soapPort() + "/ObjectService";
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <wsdl:definitions xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:xsd="http://www.w3.org/2001/XMLSchema" xmlns:tns="http://soap.npoj.ptit.edu.vn/object/" targetNamespace="http://soap.npoj.ptit.edu.vn/object/" name="ObjectService">
                  <wsdl:types><xsd:schema targetNamespace="http://soap.npoj.ptit.edu.vn/object/" elementFormDefault="unqualified">
                    <xsd:complexType name="ProductY"><xsd:sequence><xsd:element name="name" type="xsd:string"/><xsd:element name="price" type="xsd:double"/><xsd:element name="taxRate" type="xsd:double"/><xsd:element name="discount" type="xsd:double"/><xsd:element name="finalPrice" type="xsd:double"/></xsd:sequence></xsd:complexType>
                    <xsd:complexType name="Customer"><xsd:sequence><xsd:element name="customerId" type="xsd:string"/><xsd:element name="purchaseCount" type="xsd:int"/><xsd:element name="totalSpent" type="xsd:double"/></xsd:sequence></xsd:complexType>
                    <xsd:complexType name="StatusResponse"><xsd:sequence><xsd:element name="status" type="xsd:string"/></xsd:sequence></xsd:complexType>
                    <xsd:element name="requestProductY"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="requestProductYResponse"><xsd:complexType><xsd:sequence><xsd:element name="data" type="tns:ProductY"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitProductY"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="data" type="tns:ProductY"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitProductYResponse" type="tns:StatusResponse"/>
                    <xsd:element name="requestListCustomer"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="requestListCustomerResponse"><xsd:complexType><xsd:sequence><xsd:element name="data" type="tns:Customer" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitListCustomer"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="data" type="tns:Customer" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitListCustomerResponse" type="tns:StatusResponse"/>
                  </xsd:schema></wsdl:types>
                  %s
                  <wsdl:portType name="ObjectService">%s</wsdl:portType>
                  <wsdl:binding name="ObjectServicePortBinding" type="tns:ObjectService"><soap:binding transport="http://schemas.xmlsoap.org/soap/http" style="document"/>%s</wsdl:binding>
                  <wsdl:service name="ObjectService"><wsdl:port name="ObjectServicePort" binding="tns:ObjectServicePortBinding"><soap:address location="%s"/></wsdl:port></wsdl:service>
                </wsdl:definitions>
                """.formatted(
                wsdlMessages("requestProductY", "submitProductY", "requestListCustomer",
                        "submitListCustomer"),
                wsdlOperations("requestProductY", "submitProductY", "requestListCustomer",
                        "submitListCustomer"),
                wsdlBindings("requestProductY", "submitProductY", "requestListCustomer",
                        "submitListCustomer"), address);
    }

    private static String wsdlMessages(String... operations) {
        return Arrays.stream(operations).map(operation ->
                "<wsdl:message name=\"" + operation + "\"><wsdl:part name=\"parameters\" element=\"tns:"
                        + operation + "\"/></wsdl:message><wsdl:message name=\"" + operation
                        + "Response\"><wsdl:part name=\"parameters\" element=\"tns:"
                        + operation + "Response\"/></wsdl:message>")
                .collect(java.util.stream.Collectors.joining());
    }

    private static String wsdlOperations(String... operations) {
        return Arrays.stream(operations).map(operation -> "<wsdl:operation name=\"" + operation
                + "\"><wsdl:input message=\"tns:" + operation
                + "\"/><wsdl:output message=\"tns:" + operation
                + "Response\"/></wsdl:operation>")
                .collect(java.util.stream.Collectors.joining());
    }

    private static String wsdlBindings(String... operations) {
        return Arrays.stream(operations).map(operation -> "<wsdl:operation name=\"" + operation
                + "\"><soap:operation soapAction=\"\"/><wsdl:input><soap:body use=\"literal\"/></wsdl:input>"
                + "<wsdl:output><soap:body use=\"literal\"/></wsdl:output></wsdl:operation>")
                .collect(java.util.stream.Collectors.joining());
    }

    private String mixedWsdl() {
        String address = "http://" + networkProperties.bindAddress() + ":"
                + remoteProperties.soapPort() + "/MixedProductService";
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <wsdl:definitions xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:xsd="http://www.w3.org/2001/XMLSchema" xmlns:tns="http://soap.npoj.ptit.edu.vn/mixed/" targetNamespace="http://soap.npoj.ptit.edu.vn/mixed/" name="MixedProductService">
                  <wsdl:types><xsd:schema targetNamespace="http://soap.npoj.ptit.edu.vn/mixed/" elementFormDefault="unqualified">
                    <xsd:complexType name="Product"><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="requestId" type="xsd:string"/><xsd:element name="profile" type="xsd:string"/><xsd:element name="id" type="xsd:string"/><xsd:element name="code" type="xsd:string"/><xsd:element name="discountCode" type="xsd:string"/><xsd:element name="discount" type="xsd:int"/></xsd:sequence></xsd:complexType>
                    <xsd:element name="getProduct"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="getProductResponse"><xsd:complexType><xsd:sequence><xsd:element name="product" type="tns:Product"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="order"><xsd:complexType><xsd:sequence><xsd:element name="product" type="tns:Product"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="orderResponse"><xsd:complexType><xsd:sequence><xsd:element name="status" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                  </xsd:schema></wsdl:types>
                  <wsdl:message name="getProduct"><wsdl:part name="parameters" element="tns:getProduct"/></wsdl:message><wsdl:message name="getProductResponse"><wsdl:part name="parameters" element="tns:getProductResponse"/></wsdl:message>
                  <wsdl:message name="order"><wsdl:part name="parameters" element="tns:order"/></wsdl:message><wsdl:message name="orderResponse"><wsdl:part name="parameters" element="tns:orderResponse"/></wsdl:message>
                  <wsdl:portType name="MixedProductService"><wsdl:operation name="getProduct"><wsdl:input message="tns:getProduct"/><wsdl:output message="tns:getProductResponse"/></wsdl:operation><wsdl:operation name="order"><wsdl:input message="tns:order"/><wsdl:output message="tns:orderResponse"/></wsdl:operation></wsdl:portType>
                  <wsdl:binding name="MixedProductServicePortBinding" type="tns:MixedProductService"><soap:binding transport="http://schemas.xmlsoap.org/soap/http" style="document"/><wsdl:operation name="getProduct"><soap:operation soapAction=""/><wsdl:input><soap:body use="literal"/></wsdl:input><wsdl:output><soap:body use="literal"/></wsdl:output></wsdl:operation><wsdl:operation name="order"><soap:operation soapAction=""/><wsdl:input><soap:body use="literal"/></wsdl:input><wsdl:output><soap:body use="literal"/></wsdl:output></wsdl:operation></wsdl:binding>
                  <wsdl:service name="MixedProductService"><wsdl:port name="MixedProductServicePort" binding="tns:MixedProductServicePortBinding"><soap:address location="%s"/></wsdl:port></wsdl:service>
                </wsdl:definitions>
                """.formatted(address);
    }

    private static String envelope(String body) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><soap:Envelope xmlns:soap=\""
                + SOAP_NS + "\"><soap:Body>" + body + "</soap:Body></soap:Envelope>";
    }

    private static String fault(String message) {
        return envelope("<soap:Fault><faultcode>soap:Client</faultcode><faultstring>"
                + message + "</faultstring></soap:Fault>");
    }

    private static void respond(HttpExchange exchange, int status, String contentType, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    @Override
    public synchronized void stop() {
        if (server != null) server.stop(0);
        if (executor != null) executor.close();
        server = null;
        executor = null;
        running.set(false);
    }

    @Override public boolean isRunning() { return running.get(); }
    @Override public int getPhase() { return Integer.MAX_VALUE - 90; }
}
