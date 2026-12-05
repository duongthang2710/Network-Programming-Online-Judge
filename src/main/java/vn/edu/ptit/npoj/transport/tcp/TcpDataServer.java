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
    public static final String RECORD_PAYLOAD_PREFIX = "RECORDS:";
    public static final String LEGACY_PAIR_PREFIX = "LEGACY_PAIR:";
    public static final String LEGACY_CAESAR_PREFIX = "LEGACY_CAESAR:";
    public static final String LEGACY_SINGLE_INT_PREFIX = "LEGACY_SINGLE_INT:";
    public static final String LEGACY_BLOCK_PREFIX = "LEGACY_BLOCK:";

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
            if (challenge.payload().startsWith(LEGACY_PAIR_PREFIX)) {
                int[] values = integerValues(challenge.payload().substring(LEGACY_PAIR_PREFIX.length()));
                if (values.length != 2) throw new IllegalStateException("Legacy pair requires two integers");
                output.writeInt(values[0]);
                output.writeInt(values[1]);
            } else if (challenge.payload().startsWith(LEGACY_CAESAR_PREFIX)) {
                String value = challenge.payload().substring(LEGACY_CAESAR_PREFIX.length());
                int separator = value.lastIndexOf(';');
                if (separator < 0) throw new IllegalStateException("Legacy Caesar payload is invalid");
                output.writeUTF(value.substring(0, separator));
                output.writeInt(Integer.parseInt(value.substring(separator + 1)));
            } else if (challenge.payload().startsWith(LEGACY_SINGLE_INT_PREFIX)) {
                output.writeInt(Integer.parseInt(
                        challenge.payload().substring(LEGACY_SINGLE_INT_PREFIX.length())));
            } else if (challenge.payload().startsWith(LEGACY_BLOCK_PREFIX)) {
                String value = challenge.payload().substring(LEGACY_BLOCK_PREFIX.length());
                int separator = value.indexOf(';');
                if (separator < 0) throw new IllegalStateException("Legacy block payload is invalid");
                output.writeInt(Integer.parseInt(value.substring(0, separator)));
                output.writeUTF(value.substring(separator + 1));
            } else if (challenge.payload().startsWith(RECORD_PAYLOAD_PREFIX)) {
                String records = challenge.payload().substring(RECORD_PAYLOAD_PREFIX.length());
                String[] rows = records.isEmpty() ? new String[0] : records.split("\\|", -1);
                output.writeInt(rows.length);
                for (String row : rows) {
                    String[] fields = row.split(",", -1);
                    if (fields.length != 3) throw new IllegalStateException("Invalid TCP data record");
                    output.writeUTF(fields[0]);
                    output.writeDouble(Double.parseDouble(fields[1]));
                    output.writeInt(Integer.parseInt(fields[2]));
                }
            } else if (challenge.payload().startsWith(DOUBLE_PAYLOAD_PREFIX)) {
                double[] values = Arrays.stream(challenge.payload()
                                .substring(DOUBLE_PAYLOAD_PREFIX.length()).split(","))
                        .mapToDouble(Double::parseDouble)
                        .toArray();
                output.writeInt(values.length);
                for (double value : values) output.writeDouble(value);
            } else {
                int[] values = integerValues(challenge.payload());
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

    private static int[] integerValues(String csv) {
        return Arrays.stream(csv.split(",")).mapToInt(Integer::parseInt).toArray();
    }

    private void fail(UUID attemptId, Verdict verdict, String code) {
        if (attemptId != null) {
            judge.fail(attemptId, verdict, code);
        }
    }
}
