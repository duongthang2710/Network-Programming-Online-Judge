package vn.edu.ptit.npoj.transport.soap;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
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
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.config.RemoteProtocolProperties;

@Component
public class SoapServerLifecycle implements SmartLifecycle {
    private static final String SOAP_NS = "http://schemas.xmlsoap.org/soap/envelope/";
    private static final String SERVICE_NS = SOAP.DataService.NAMESPACE;
    private static final String MIXED_SERVICE_NS = SOAP.MixedProductService.NAMESPACE;
    private final RemoteProtocolProperties remoteProperties;
    private final NetworkProperties networkProperties;
    private final SoapDataServiceAdapter service;
    private final MixedSoapServiceAdapter mixedService;
    private final AtomicBoolean running = new AtomicBoolean();
    private HttpServer server;
    private ExecutorService executor;

    public SoapServerLifecycle(RemoteProtocolProperties remoteProperties,
                               NetworkProperties networkProperties,
                               SoapDataServiceAdapter service,
                               MixedSoapServiceAdapter mixedService) {
        this.remoteProperties = remoteProperties;
        this.networkProperties = networkProperties;
        this.service = service;
        this.mixedService = mixedService;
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
            server.start();
            running.set(true);
        } catch (IOException exception) {
            stop();
            throw new IllegalStateException("Cannot start SOAP server", exception);
        }
    }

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
            case "getData" -> envelope("<ns:getDataResponse xmlns:ns=\"" + SERVICE_NS + "\">"
                    + service.getData(studentCode, qCode).stream()
                    .map(value -> "<data>" + value + "</data>")
                    .collect(java.util.stream.Collectors.joining())
                    + "</ns:getDataResponse>");
            case "submitDataInt" -> envelope("<ns:submitDataIntResponse xmlns:ns=\""
                    + SERVICE_NS + "\"><status>" + service.submitDataInt(studentCode, qCode,
                    Integer.parseInt(text(operation, "sum")))
                    + "</status></ns:submitDataIntResponse>");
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

    private String wsdl() {
        String address = "http://" + networkProperties.bindAddress() + ":"
                + remoteProperties.soapPort() + "/DataService";
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <wsdl:definitions xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:xsd="http://www.w3.org/2001/XMLSchema" xmlns:tns="http://soap.npoj.ptit.edu.vn/" targetNamespace="http://soap.npoj.ptit.edu.vn/" name="DataService">
                  <wsdl:types><xsd:schema targetNamespace="http://soap.npoj.ptit.edu.vn/" elementFormDefault="unqualified">
                    <xsd:element name="getData"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="getDataResponse"><xsd:complexType><xsd:sequence><xsd:element name="data" type="xsd:int" minOccurs="0" maxOccurs="unbounded"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitDataInt"><xsd:complexType><xsd:sequence><xsd:element name="studentCode" type="xsd:string"/><xsd:element name="qCode" type="xsd:string"/><xsd:element name="sum" type="xsd:int"/></xsd:sequence></xsd:complexType></xsd:element>
                    <xsd:element name="submitDataIntResponse"><xsd:complexType><xsd:sequence><xsd:element name="status" type="xsd:string"/></xsd:sequence></xsd:complexType></xsd:element>
                  </xsd:schema></wsdl:types>
                  <wsdl:message name="getData"><wsdl:part name="parameters" element="tns:getData"/></wsdl:message><wsdl:message name="getDataResponse"><wsdl:part name="parameters" element="tns:getDataResponse"/></wsdl:message>
                  <wsdl:message name="submitDataInt"><wsdl:part name="parameters" element="tns:submitDataInt"/></wsdl:message><wsdl:message name="submitDataIntResponse"><wsdl:part name="parameters" element="tns:submitDataIntResponse"/></wsdl:message>
                  <wsdl:portType name="DataService"><wsdl:operation name="getData"><wsdl:input message="tns:getData"/><wsdl:output message="tns:getDataResponse"/></wsdl:operation><wsdl:operation name="submitDataInt"><wsdl:input message="tns:submitDataInt"/><wsdl:output message="tns:submitDataIntResponse"/></wsdl:operation></wsdl:portType>
                  <wsdl:binding name="DataServicePortBinding" type="tns:DataService"><soap:binding transport="http://schemas.xmlsoap.org/soap/http" style="document"/><wsdl:operation name="getData"><soap:operation soapAction=""/><wsdl:input><soap:body use="literal"/></wsdl:input><wsdl:output><soap:body use="literal"/></wsdl:output></wsdl:operation><wsdl:operation name="submitDataInt"><soap:operation soapAction=""/><wsdl:input><soap:body use="literal"/></wsdl:input><wsdl:output><soap:body use="literal"/></wsdl:output></wsdl:operation></wsdl:binding>
                  <wsdl:service name="DataService"><wsdl:port name="DataServicePort" binding="tns:DataServicePortBinding"><soap:address location="%s"/></wsdl:port></wsdl:service>
                </wsdl:definitions>
                """.formatted(address);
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
