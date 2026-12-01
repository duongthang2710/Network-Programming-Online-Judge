package vn.edu.ptit.npoj.transport.tcp;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.Arrays;
import java.util.UUID;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.HandshakeParser;
import vn.edu.ptit.npoj.transport.common.TransportProtocolException;

@Component
public class TcpDataServer extends AbstractManagedTcpServer {
    public static final String DOUBLE_PAYLOAD_PREFIX = "DOUBLE:";

    private final NetworkJudge judge;

    public TcpDataServer(NetworkProperties properties, NetworkJudge judge) {
        super(properties, properties.tcpDataPort(), "tcp-data");
        this.judge = judge;
    }

    @Override
    protected void handle(Socket socket) throws Exception {
        UUID attemptId = null;
        try {
            var input = new DataInputStream(socket.getInputStream());
            var output = new DataOutputStream(socket.getOutputStream());
            String rawHandshake = limited(input.readUTF());
            var handshake = HandshakeParser.parseTcp(rawHandshake);
            var challenge = judge.begin(
                    handshake.studentCode(), handshake.qCode(), ProtocolType.TCP_DATA
            );
            attemptId = challenge.attemptId();
            if (challenge.payload().startsWith(DOUBLE_PAYLOAD_PREFIX)) {
                double[] values = Arrays.stream(challenge.payload()
                                .substring(DOUBLE_PAYLOAD_PREFIX.length()).split(","))
                        .mapToDouble(Double::parseDouble)
                        .toArray();
                output.writeInt(values.length);
                for (double value : values) output.writeDouble(value);
            } else {
                int[] values = Arrays.stream(challenge.payload().split(","))
                        .mapToInt(Integer::parseInt)
                        .toArray();
                output.writeInt(values.length);
                for (int value : values) output.writeInt(value);
            }
            output.flush();

            String answer = limited(input.readUTF());
            judge.submitTcp(attemptId, answer, ProtocolType.TCP_DATA);
        } catch (SocketTimeoutException exception) {
            fail(attemptId, Verdict.TIMEOUT, "TCP_DATA_TIMEOUT");
            throw exception;
        } catch (TransportProtocolException exception) {
            fail(attemptId, Verdict.PROTOCOL_ERROR, exception.code());
            throw exception;
        } catch (java.io.IOException exception) {
            fail(attemptId, Verdict.DISCONNECTED, "TCP_DATA_DISCONNECTED");
            throw exception;
        }
    }

    private String limited(String value) throws TransportProtocolException {
        if (value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length
                > properties().maxInboundBytes()) {
            throw new TransportProtocolException(
                    "PAYLOAD_TOO_LARGE", "Inbound UTF payload exceeds configured limit"
            );
        }
        return value;
    }

    private void fail(UUID attemptId, Verdict verdict, String code) {
        if (attemptId != null) {
            judge.fail(attemptId, verdict, code);
        }
    }
}
