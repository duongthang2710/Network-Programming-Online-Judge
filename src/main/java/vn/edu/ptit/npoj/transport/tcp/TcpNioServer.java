package vn.edu.ptit.npoj.transport.tcp;

import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.UUID;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.judge.Q1561Handler;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.FrameCodec;
import vn.edu.ptit.npoj.transport.common.HandshakeParser;
import vn.edu.ptit.npoj.transport.common.TransportProtocolException;

@Component
public class TcpNioServer extends AbstractManagedTcpServer {
    private final NetworkJudge judge;

    public TcpNioServer(NetworkProperties properties, NetworkJudge judge) {
        super(properties, properties.tcpNioPort(), "tcp-nio");
        this.judge = judge;
    }

    protected void handle(Socket socket) throws Exception {
        UUID attemptId = null;
        try {
            String raw = FrameCodec.readUtf8(socket.getInputStream(), properties().maxInboundBytes());
            var handshake = HandshakeParser.parseTcp(raw);
            var challenge = judge.begin(handshake.studentCode(), handshake.qCode(), ProtocolType.TCP_NIO);
            attemptId = challenge.attemptId();
            String[] frames = challenge.payload().split(Q1561Handler.FRAME_SEPARATOR, -1);
            if (frames.length < 2 || frames.length > 3) {
                throw new IllegalStateException("TCP NIO challenge must contain two or three frames");
            }
            for (String frame : frames) FrameCodec.writeUtf8(socket.getOutputStream(), frame, properties().maxInboundBytes());
            String answer = FrameCodec.readUtf8(socket.getInputStream(), properties().maxInboundBytes());
            judge.submitTcp(attemptId, answer, ProtocolType.TCP_NIO);
        } catch (SocketTimeoutException exception) {
            fail(attemptId, Verdict.TIMEOUT, "TCP_NIO_TIMEOUT"); throw exception;
        } catch (TransportProtocolException exception) {
            fail(attemptId, Verdict.PROTOCOL_ERROR, exception.code()); throw exception;
        } catch (java.io.IOException exception) {
            fail(attemptId, Verdict.DISCONNECTED, "TCP_NIO_DISCONNECTED"); throw exception;
        }
    }

    private void fail(UUID attemptId, Verdict verdict, String code) {
        if (attemptId != null) judge.fail(attemptId, verdict, code);
    }
}
