package vn.edu.ptit.npoj.application.attempt;

import org.springframework.stereotype.Service;
import vn.edu.ptit.npoj.config.ApplicationProperties;
import vn.edu.ptit.npoj.config.GrpcProperties;
import vn.edu.ptit.npoj.config.MixedProtocolProperties;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.config.RemoteProtocolProperties;
import vn.edu.ptit.npoj.config.RestProtocolProperties;
import vn.edu.ptit.npoj.config.WebSocketProperties;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Service
public class ExamServerResolver {

    private final ApplicationProperties application;
    private final NetworkProperties network;
    private final RemoteProtocolProperties remote;
    private final RestProtocolProperties rest;
    private final GrpcProperties grpc;
    private final MixedProtocolProperties mixed;
    private final WebSocketProperties websocket;

    public ExamServerResolver(
            ApplicationProperties application,
            NetworkProperties network,
            RemoteProtocolProperties remote,
            RestProtocolProperties rest,
            GrpcProperties grpc,
            MixedProtocolProperties mixed,
            WebSocketProperties websocket
    ) {
        this.application = application;
        this.network = network;
        this.remote = remote;
        this.rest = rest;
        this.grpc = grpc;
        this.mixed = mixed;
        this.websocket = websocket;
    }

    public ExamServerDescriptor resolve(ProtocolType protocol) {
        String local = application.publicHost();
        return switch (protocol) {
            case WEBSOCKET -> {
                var uri = java.net.URI.create(websocket.publicUrl());
                yield descriptor(uri.getHost(), uri.getPort() >= 0 ? uri.getPort()
                        : "wss".equals(uri.getScheme()) ? 443 : 80, websocket.publicUrl(), false);
            }
            case WS_DATA -> localWs(local, "WS/DataService");
            case WS_CHARACTER -> localWs(local, "WS/CharacterService");
            case WS_OBJECT -> localWs(local, "WS/ObjectService");
            case SOAP_DATA -> localWs(local, "DataService");
            case SOAP_CHARACTER -> localWs(local, "CharacterService");
            case SOAP_OBJECT -> localWs(local, "ObjectService");
            case RMI_BYTE -> descriptor(local, remote.rmiRegistryPort(), "rmi://" + local + ":" + remote.rmiRegistryPort() + "/RMIByteService", false);
            case RMI_DATA -> descriptor(local, remote.rmiRegistryPort(), "rmi://" + local + ":" + remote.rmiRegistryPort() + "/RMIDataService", false);
            case RMI_CHARACTER -> descriptor(local, remote.rmiRegistryPort(), "rmi://" + local + ":" + remote.rmiRegistryPort() + "/RMICharacterService", false);
            case RMI_OBJECT -> descriptor(local, remote.rmiRegistryPort(), "rmi://" + local + ":" + remote.rmiRegistryPort() + "/RMIObjectService", false);
            case TCP_BYTE_RAW -> tcp(local, network.tcpRawPort());
            case TCP_DATA -> tcp(local, network.tcpDataPort());
            case TCP_CHARACTER -> tcp(local, network.tcpCharacterPort());
            case TCP_OBJECT -> tcp(local, network.tcpObjectPort());
            case TCP_GZIP -> tcp(local, network.tcpGzipPort());
            case TCP_NIO -> tcp(local, network.tcpNioPort());
            case UDP_DATA -> udp(local, network.udpDataPort());
            case UDP_STRING -> udp(local, network.udpStringPort());
            case UDP_OBJECT -> udp(local, network.udpObjectPort());
            case REST_DATA, REST_CHARACTER, REST_OBJECT, REST_METHOD, REST_HEADER, REST_PATH ->
                    descriptor(local, rest.port(), "http://" + local + ":" + rest.port() + "/api/rest", false);
            case GRPC_DATA, GRPC_CHARACTER, GRPC_OBJECT ->
                    descriptor(local, grpc.port(), local + ":" + grpc.port(), false);
            case MIXED -> descriptor(local, mixed.tcpPort(),
                    "tcp://" + local + ":" + mixed.tcpPort() + " (UDP " + mixed.udpPort() + ")", false);
        };
    }

    private ExamServerDescriptor localWs(String host, String service) {
        return descriptor(host, remote.soapPort(),
                "http://" + host + ":" + remote.soapPort() + "/" + service + "?wsdl", false);
    }

    private ExamServerDescriptor tcp(String host, int port) {
        return descriptor(host, port, "tcp://" + host + ":" + port, false);
    }

    private ExamServerDescriptor udp(String host, int port) {
        return descriptor(host, port, "udp://" + host + ":" + port, false);
    }

    private ExamServerDescriptor descriptor(String host, int port, String endpoint, boolean external) {
        return new ExamServerDescriptor(host, port, endpoint, external);
    }
}
