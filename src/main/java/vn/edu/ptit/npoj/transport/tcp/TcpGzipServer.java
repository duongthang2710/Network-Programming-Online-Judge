package vn.edu.ptit.npoj.transport.tcp;

import java.io.ByteArrayOutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.HandshakeParser;
import vn.edu.ptit.npoj.transport.common.TransportProtocolException;

@Component
public class TcpGzipServer extends AbstractManagedTcpServer {
    private final NetworkJudge judge;

    public TcpGzipServer(NetworkProperties properties, NetworkJudge judge) {
        super(properties, properties.tcpGzipPort(), "tcp-gzip");
        this.judge = judge;
    }

    protected void handle(Socket socket) throws Exception {
        UUID attemptId = null;
        try (var gzipInput = new GZIPInputStream(socket.getInputStream());
             var gzipOutput = new GZIPOutputStream(socket.getOutputStream(), true)) {
            var handshake = HandshakeParser.parseTcp(readLine(gzipInput));
            var challenge = judge.begin(handshake.studentCode(), handshake.qCode(), ProtocolType.TCP_GZIP);
            attemptId = challenge.attemptId();
            writeLine(gzipOutput, challenge.payload());
            String answer = readLine(gzipInput);
            judge.submitTcp(attemptId, answer, ProtocolType.TCP_GZIP);
        } catch (SocketTimeoutException exception) {
            fail(attemptId, Verdict.TIMEOUT, "TCP_GZIP_TIMEOUT"); throw exception;
        } catch (TransportProtocolException exception) {
            fail(attemptId, Verdict.PROTOCOL_ERROR, exception.code()); throw exception;
        } catch (java.io.IOException exception) {
            fail(attemptId, Verdict.DISCONNECTED, "TCP_GZIP_DISCONNECTED"); throw exception;
        }
    }

    private String readLine(GZIPInputStream input) throws java.io.IOException, TransportProtocolException {
        var bytes = new ByteArrayOutputStream();
        for (int value; (value = input.read()) != -1;) {
            if (value == '\n') return bytes.toString(StandardCharsets.UTF_8).replaceFirst("\\r$", "");
            if (bytes.size() >= properties().maxInboundBytes())
                throw new TransportProtocolException("PAYLOAD_TOO_LARGE", "GZIP line exceeds configured limit");
            bytes.write(value);
        }
        throw new TransportProtocolException("UNEXPECTED_EOF", "GZIP line is missing");
    }

    private static void writeLine(GZIPOutputStream output, String value) throws java.io.IOException {
        output.write((value + "\n").getBytes(StandardCharsets.UTF_8));
        output.flush();
    }

    private void fail(UUID attemptId, Verdict verdict, String code) {
        if (attemptId != null) judge.fail(attemptId, verdict, code);
    }
}
