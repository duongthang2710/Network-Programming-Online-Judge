package vn.edu.ptit.npoj.transport.tcp;

import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.HandshakeParser;
import vn.edu.ptit.npoj.transport.common.TransportIo;
import vn.edu.ptit.npoj.transport.common.TransportProtocolException;

@Component
public class TcpRawServer extends AbstractManagedTcpServer {

    private final NetworkJudge judge;

    public TcpRawServer(NetworkProperties properties, NetworkJudge judge) {
        super(properties, properties.tcpRawPort(), "tcp-raw");
        this.judge = judge;
    }

    @Override
    protected void handle(Socket socket) throws Exception {
        UUID attemptId = null;
        try {
            String rawHandshake = readMessage(socket);
            var handshake = HandshakeParser.parseTcp(rawHandshake);
            var challenge = judge.begin(
                    handshake.studentCode(), handshake.qCode(), ProtocolType.TCP_BYTE_RAW
            );
            attemptId = challenge.attemptId();
            socket.getOutputStream().write(challenge.payload().getBytes(StandardCharsets.UTF_8));
            socket.getOutputStream().flush();

            String answer = readMessage(socket);
            judge.submitTcp(attemptId, answer, ProtocolType.TCP_BYTE_RAW);
        } catch (SocketTimeoutException exception) {
            if (attemptId != null) {
                judge.fail(attemptId, Verdict.TIMEOUT, "TCP_RAW_TIMEOUT");
            }
            throw exception;
        } catch (TransportProtocolException exception) {
            if (attemptId != null) {
                judge.fail(attemptId, Verdict.PROTOCOL_ERROR, exception.code());
            }
            throw exception;
        } catch (java.io.IOException exception) {
            if (attemptId != null) {
                judge.fail(attemptId, Verdict.DISCONNECTED, "TCP_RAW_DISCONNECTED");
            }
            throw exception;
        }
    }

    private String readMessage(Socket socket) throws Exception {
        return TransportIo.readUtf8UntilIdle(
                socket,
                properties().maxInboundBytes(),
                Math.toIntExact(properties().operationTimeout().toMillis()),
                Math.toIntExact(properties().rawIdleTimeout().toMillis())
        );
    }
}
