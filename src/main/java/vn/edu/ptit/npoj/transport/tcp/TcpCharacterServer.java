package vn.edu.ptit.npoj.transport.tcp;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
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
public class TcpCharacterServer extends AbstractManagedTcpServer {

    private final NetworkJudge judge;

    public TcpCharacterServer(NetworkProperties properties, NetworkJudge judge) {
        super(properties, properties.tcpCharacterPort(), "tcp-character");
        this.judge = judge;
    }

    @Override
    protected void handle(Socket socket) throws Exception {
        UUID attemptId = null;
        try {
            var reader = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.UTF_8
            ));
            var writer = new BufferedWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8
            ));
            String rawHandshake = TransportIo.readLineLimited(
                    reader, properties().maxInboundBytes()
            );
            var handshake = HandshakeParser.parseTcp(rawHandshake);
            var challenge = judge.begin(
                    handshake.studentCode(), handshake.qCode(), ProtocolType.TCP_CHARACTER
            );
            attemptId = challenge.attemptId();
            writer.write(challenge.payload());
            writer.newLine();
            writer.flush();

            String answer = TransportIo.readLineLimited(
                    reader, properties().maxInboundBytes()
            );
            judge.submitTcp(attemptId, answer, ProtocolType.TCP_CHARACTER);
        } catch (SocketTimeoutException exception) {
            fail(attemptId, Verdict.TIMEOUT, "TCP_CHARACTER_TIMEOUT");
            throw exception;
        } catch (TransportProtocolException exception) {
            fail(attemptId, Verdict.PROTOCOL_ERROR, exception.code());
            throw exception;
        } catch (java.io.IOException exception) {
            fail(attemptId, Verdict.DISCONNECTED, "TCP_CHARACTER_DISCONNECTED");
            throw exception;
        }
    }

    private void fail(UUID attemptId, Verdict verdict, String code) {
        if (attemptId != null) {
            judge.fail(attemptId, verdict, code);
        }
    }
}
