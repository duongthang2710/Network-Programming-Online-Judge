package vn.edu.ptit.npoj.transport.soap;

import java.io.ByteArrayInputStream;
import java.util.*;
import java.util.stream.Collectors;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** SOAP 1.1 wire compatibility for clients generated from PTIT WSDLs. No upstream calls. */
final class PtitSoapEndpoint {
    static final String NS = "http://soap.server.network.judge.dblab.ptit/";
    private static final String SOAP = "http://schemas.xmlsoap.org/soap/envelope/";
    private static final JsonMapper JSON = JsonMapper.builder().build();
    // Field order matches the JAXB schemas published by PTIT.
    private static final Map<String, String> OBJECTS = Map.ofEntries(
            Map.entry("productY", "discount:float,finalPrice:float,price:float,taxRate:float"),
            Map.entry("employee", "endDate:dateTime,startDate:dateTime,workingDays:int"),
            Map.entry("employeeY", "name:string,startDate:dateTime"),
            Map.entry("student", "name:string,score:float"),
            Map.entry("studentY", "name:string,score:float,studentId:string,subject:string"),
            Map.entry("order", "amount:float,customerId:string,status:string"),
            Map.entry("orderY", "customerId:string,orderDate:dateTime,orderId:string,status:string"),
            Map.entry("project", "completionPercentage:float,dueDate:dateTime,projectId:string,projectName:string"),
            Map.entry("customer", "customerId:string,location:string,purchaseCount:int,totalSpent:float"),
            Map.entry("customerY", "customerId:string,lastTransactionDate:dateTime"));
    private record Operation(String name, String type, boolean list, boolean submit) { }
    private final SoapDataServiceAdapter data;
    private final SoapCharacterServiceAdapter character;
    private final SoapObjectServiceAdapter object;

    PtitSoapEndpoint(SoapDataServiceAdapter data, SoapCharacterServiceAdapter character, SoapObjectServiceAdapter object) {
        this.data = data; this.character = character; this.object = object;
    }

    private List<Operation> operations(String service) {
        return switch (service) {
            case "DataService" -> List.of(new Operation("getData", "int", true, false),
                    new Operation("getDataDouble", "double", false, false),
                    new Operation("submitDataInt", "int", false, true),
                    new Operation("submitDataString", "string", false, true),
                    new Operation("submitDataIntArray", "int", true, true),
                    new Operation("submitDataStringArray", "string", true, true));
            case "CharacterService" -> List.of(new Operation("requestString", "string", false, false),
                    new Operation("requestStringArray", "string", true, false),
                    new Operation("requestCharacter", "unsignedShort", true, false),
                    new Operation("submitString", "string", false, true),
                    new Operation("submitStringArray", "string", true, true),
                    new Operation("submitCharacterString", "string", false, true),
                    new Operation("submitCharacterStringArray", "string", true, true),
                    new Operation("submitCharacterCharArray", "unsignedShort", true, true));
            case "ObjectService" -> {
                var result = new ArrayList<Operation>();
                OBJECTS.keySet().stream().sorted().forEach(type -> {
                    String suffix = Character.toUpperCase(type.charAt(0)) + type.substring(1);
                    boolean list = !type.equals("productY") && !type.equals("employee");
                    result.add(new Operation("request" + (list ? "List" : "") + suffix, type, list, false));
                    result.add(new Operation("submit" + (list ? "List" : "") + suffix, type, list, true));
                });
                yield result;
            }
            default -> throw new IllegalArgumentException("Unknown WS service");
        };
    }

    String invoke(String service, byte[] request) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var document = factory.newDocumentBuilder().parse(new ByteArrayInputStream(request));
        var body = (Element) document.getElementsByTagNameNS(SOAP, "Body").item(0);
        if (body == null) throw new IllegalArgumentException("Missing SOAP body");
        Element call = children(body, null).stream().findFirst().orElseThrow();
        if (!NS.equals(call.getNamespaceURI())) throw new IllegalArgumentException("Unexpected SOAP namespace");
        Operation operation = operations(service).stream().filter(op -> op.name.equals(call.getLocalName()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown WS method"));
        String student = text(call, "studentCode"), qCode = text(call, "qCode");
        String result = "";
        if (service.equals("DataService")) {
            result = switch (operation.name) {
                case "getData" -> returns(data.getData(student, qCode));
                case "getDataDouble" -> tag("return", Double.toString(data.getDataDouble(student, qCode)));
                case "submitDataInt" -> { data.submitDataInt(student, qCode, Integer.parseInt(text(call, "data"))); yield ""; }
                case "submitDataString" -> { data.submitDataString(student, qCode, text(call, "data")); yield ""; }
                case "submitDataIntArray" -> { data.submitDataIntArray(student, qCode, values(call).stream().map(Integer::valueOf).toList()); yield ""; }
                case "submitDataStringArray" -> { data.submitDataStringArray(student, qCode, values(call)); yield ""; }
                default -> throw new IllegalArgumentException("Unknown WS data operation");
            };
        } else if (service.equals("CharacterService")) {
            result = switch (operation.name) {
                case "requestString" -> tag("return", character.requestString(student, qCode));
                case "requestStringArray" -> returns(character.requestStringArray(student, qCode));
                case "requestCharacter" -> returns(character.requestCharacter(student, qCode));
                case "submitString", "submitCharacterString" -> { character.submitString(student, qCode, text(call, "data")); yield ""; }
                case "submitStringArray", "submitCharacterStringArray" -> { character.submitStringArray(student, qCode, values(call)); yield ""; }
                case "submitCharacterCharArray" -> { character.submitCharacterCharArray(student, qCode, values(call).stream().map(Integer::valueOf).toList()); yield ""; }
                default -> throw new IllegalArgumentException("Unknown WS character operation");
            };
        } else if (operation.submit) {
            JsonNode answer;
            if (operation.list) {
                var rows = JSON.createArrayNode();
                for (var row : children(call, "data")) rows.add(readObject(row, operation.type));
                answer = rows;
            } else answer = readObject(children(call, "data").stream().findFirst().orElseThrow(), operation.type);
            object.submitPtit(student, qCode, JSON.writeValueAsString(answer));
        } else {
            JsonNode payload = JSON.readTree(object.requestPtit(student, qCode));
            if (operation.list) {
                if (!payload.isArray()) throw new IllegalArgumentException("Expected WS object list");
                StringBuilder rows = new StringBuilder();
                for (var row : payload) rows.append("<return>").append(writeObject(row, operation.type)).append("</return>");
                result = rows.toString();
            } else result = "<return>" + writeObject(payload, operation.type) + "</return>";
        }
        return "<soap:Envelope xmlns:soap=\"" + SOAP + "\"><soap:Body><ns:" + operation.name
                + "Response xmlns:ns=\"" + NS + "\">" + result + "</ns:" + operation.name
                + "Response></soap:Body></soap:Envelope>";
    }

    private ObjectNode readObject(Element element, String type) {
        ObjectNode value = JSON.createObjectNode();
        for (String field : OBJECTS.get(type).split(",")) {
            String[] spec = field.split(":"); String text = text(element, spec[0]);
            if (spec[1].equals("int")) value.put(spec[0], Integer.parseInt(text));
            else if (spec[1].equals("float")) {
                float number = Float.parseFloat(text);
                if (!Float.isFinite(number)) throw new IllegalArgumentException("Non-finite SOAP number");
                value.put(spec[0], number);
            } else value.put(spec[0], text);
        }
        return value;
    }
    private String writeObject(JsonNode value, String type) {
        StringBuilder xml = new StringBuilder();
        for (String field : OBJECTS.get(type).split(",")) {
            String name = field.split(":")[0];
            if (!value.has(name)) throw new IllegalArgumentException("WS method does not match question object");
            xml.append(tag(name, value.get(name).asText()));
        }
        return xml.toString();
    }

    String wsdl(String service, String address) {
        StringBuilder schema = new StringBuilder(), messages = new StringBuilder(), port = new StringBuilder(), binding = new StringBuilder();
        if (service.equals("ObjectService")) OBJECTS.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            schema.append("<xsd:complexType name=\"").append(entry.getKey()).append("\"><xsd:sequence>");
            for (String field : entry.getValue().split(",")) {
                String[] spec = field.split(":"); schema.append(field(spec[0], "xsd:" + spec[1], false));
            }
            schema.append("</xsd:sequence></xsd:complexType>");
        });
        for (Operation op : operations(service)) {
            String type = (OBJECTS.containsKey(op.type) ? "tns:" : "xsd:") + op.type;
            schema.append("<xsd:element name=\"").append(op.name).append("\"><xsd:complexType><xsd:sequence>")
                    .append(field("studentCode", "xsd:string", false)).append(field("qCode", "xsd:string", false));
            if (op.submit) schema.append(field("data", type, op.list));
            schema.append("</xsd:sequence></xsd:complexType></xsd:element><xsd:element name=\"").append(op.name)
                    .append("Response\"><xsd:complexType><xsd:sequence>");
            if (!op.submit) schema.append(field("return", type, op.list));
            schema.append("</xsd:sequence></xsd:complexType></xsd:element>");
            for (String name : List.of(op.name, op.name + "Response")) messages.append("<wsdl:message name=\"").append(name)
                    .append("\"><wsdl:part name=\"parameters\" element=\"tns:").append(name).append("\"/></wsdl:message>");
            port.append("<wsdl:operation name=\"").append(op.name).append("\"><wsdl:input message=\"tns:")
                    .append(op.name).append("\"/><wsdl:output message=\"tns:").append(op.name).append("Response\"/></wsdl:operation>");
            binding.append("<wsdl:operation name=\"").append(op.name).append("\"><soap:operation soapAction=\"\"/>")
                    .append("<wsdl:input><soap:body use=\"literal\"/></wsdl:input><wsdl:output><soap:body use=\"literal\"/></wsdl:output></wsdl:operation>");
        }
        return "<?xml version=\"1.0\"?><wsdl:definitions xmlns:wsdl=\"http://schemas.xmlsoap.org/wsdl/\" xmlns:soap=\"http://schemas.xmlsoap.org/wsdl/soap/\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\" xmlns:tns=\"" + NS
                + "\" targetNamespace=\"" + NS + "\" name=\"" + service + "\"><wsdl:types><xsd:schema targetNamespace=\"" + NS + "\" elementFormDefault=\"unqualified\">"
                + schema + "</xsd:schema></wsdl:types>" + messages + "<wsdl:portType name=\"Soap" + service + "\">" + port
                + "</wsdl:portType><wsdl:binding name=\"Soap" + service + "PortBinding\" type=\"tns:Soap" + service + "\"><soap:binding transport=\"http://schemas.xmlsoap.org/soap/http\" style=\"document\"/>"
                + binding + "</wsdl:binding><wsdl:service name=\"" + service + "\"><wsdl:port name=\"Soap" + service + "Port\" binding=\"tns:Soap" + service
                + "PortBinding\"><soap:address location=\"" + escape(address) + "\"/></wsdl:port></wsdl:service></wsdl:definitions>";
    }
    private static String field(String name, String type, boolean list) {
        return "<xsd:element name=\"" + name + "\" type=\"" + type + "\"" + (list ? " minOccurs=\"0\" maxOccurs=\"unbounded\"" : "") + "/>";
    }
    private static String returns(Collection<?> values) { return values.stream().map(value -> tag("return", value.toString())).collect(Collectors.joining()); }
    private static List<String> values(Element element) { return children(element, "data").stream().map(Element::getTextContent).toList(); }
    private static String text(Element parent, String name) {
        var matches = children(parent, name);
        if (matches.size() != 1) throw new IllegalArgumentException("Missing WS field " + name);
        return matches.get(0).getTextContent();
    }
    private static List<Element> children(Element parent, String name) {
        var result = new ArrayList<Element>();
        for (var node = parent.getFirstChild(); node != null; node = node.getNextSibling())
            if (node instanceof Element element && (name == null || name.equals(element.getLocalName()))) result.add(element);
        return result;
    }
    private static String tag(String name, String value) { return "<" + name + ">" + escape(value) + "</" + name + ">"; }
    private static String escape(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;"); }
}
