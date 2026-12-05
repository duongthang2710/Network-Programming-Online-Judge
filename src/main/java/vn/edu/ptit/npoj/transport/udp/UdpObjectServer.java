package vn.edu.ptit.npoj.transport.udp;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import UDP.Employee;
import UDP.PricedProduct;
import UDP.Book;
import UDP.Product;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.HandshakeParser;
import vn.edu.ptit.npoj.transport.common.ObjectPayloads;
import vn.edu.ptit.npoj.transport.common.SafeObjectStreams;
import vn.edu.ptit.npoj.transport.common.TransportProtocolException;

@Component
public class UdpObjectServer extends AbstractManagedUdpServer {
    private static final int REQUEST_ID_LENGTH = 8;
    private final NetworkJudge judge;

    public UdpObjectServer(NetworkProperties properties, NetworkJudge judge) {
        super(properties, properties.udpObjectPort(), "udp-object");
        this.judge = judge;
    }

    protected void handle(byte[] payload, InetSocketAddress remote) throws Exception {
        if (payload.length > 0 && payload[0] == ';') {
            var handshake = HandshakeParser.parseUdp(new String(payload, StandardCharsets.UTF_8));
            var challenge = judge.begin(handshake.studentCode(), handshake.qCode(), ProtocolType.UDP_OBJECT);
            var bytes = new ByteArrayOutputStream();
            bytes.write(challenge.requestId().getBytes(StandardCharsets.US_ASCII));
            try (var output = new ObjectOutputStream(bytes)) {
                output.writeObject(ObjectPayloads.udpObject(challenge.payload()));
            }
            send(bytes.toByteArray(), remote);
            return;
        }
        if (payload.length <= REQUEST_ID_LENGTH) throw invalid();
        String requestId = new String(payload, 0, REQUEST_ID_LENGTH, StandardCharsets.US_ASCII);
        try (var input = SafeObjectStreams.input(
                new ByteArrayInputStream(Arrays.copyOfRange(payload, REQUEST_ID_LENGTH, payload.length)),
                properties().maxInboundBytes(), Employee.class, PricedProduct.class,
                Product.class, Book.class, String.class)) {
            Object answer = input.readObject();
            if (!(answer instanceof Employee) && !(answer instanceof PricedProduct)
                    && !(answer instanceof Product) && !(answer instanceof Book)) throw invalid();
            judge.submitUdp(requestId, ObjectPayloads.canonicalUdp((java.io.Serializable) answer),
                    ProtocolType.UDP_OBJECT);
        }
    }

    private static TransportProtocolException invalid() {
        return new TransportProtocolException(
                "INVALID_UDP_OBJECT", "Datagram must contain requestId and a supported UDP object");
    }
}
