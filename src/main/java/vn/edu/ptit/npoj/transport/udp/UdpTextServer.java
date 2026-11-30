package vn.edu.ptit.npoj.transport.udp;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.HandshakeParser;
import vn.edu.ptit.npoj.transport.common.TransportProtocolException;

abstract class UdpTextServer extends AbstractManagedUdpServer {

    private final NetworkJudge judge;
    private final ProtocolType protocolType;

    protected UdpTextServer(
            NetworkProperties properties,
            NetworkJudge judge,
            ProtocolType protocolType,
            int port,
            String listenerName
    ) {
        super(properties, port, listenerName);
        this.judge = judge;
        this.protocolType = protocolType;
    }

    @Override
    protected void handle(byte[] payload, InetSocketAddress remote) throws Exception {
        String message = decode(payload).trim();
        if (message.startsWith(";")) {
            var handshake = HandshakeParser.parseUdp(message);
            var challenge = judge.begin(
                    handshake.studentCode(), handshake.qCode(), protocolType
            );
            String response = challenge.requestId() + ";" + challenge.payload();
            send(response.getBytes(StandardCharsets.UTF_8), remote);
            return;
        }

        int separator = message.indexOf(';');
        if (separator != 8 || separator == message.length() - 1) {
            throw new TransportProtocolException(
                    "INVALID_UDP_SUBMISSION",
                    "Submission must use requestId;answer"
            );
        }
        String requestId = message.substring(0, separator);
        String answer = message.substring(separator + 1);
        judge.submitUdp(requestId, answer, protocolType);
    }

    private String decode(byte[] payload) throws TransportProtocolException {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(payload))
                    .toString();
        } catch (java.nio.charset.CharacterCodingException exception) {
            throw new TransportProtocolException("INVALID_UTF8", "Datagram is not valid UTF-8");
        }
    }
}
