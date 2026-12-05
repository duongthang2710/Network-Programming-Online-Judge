package vn.edu.ptit.npoj.transport.tcp;

import java.io.InvalidClassException;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.UUID;

import TCP.Product;
import TCP.Student;
import TCP.Address;
import TCP.Customer;
import TCP.Laptop;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.common.HandshakeParser;
import vn.edu.ptit.npoj.transport.common.ObjectPayloads;
import vn.edu.ptit.npoj.transport.common.SafeObjectStreams;

@Component
public class TcpObjectServer extends AbstractManagedTcpServer {
    private final NetworkJudge judge;

    public TcpObjectServer(NetworkProperties properties, NetworkJudge judge) {
        super(properties, properties.tcpObjectPort(), "tcp-object");
        this.judge = judge;
    }

    protected void handle(Socket socket) throws Exception {
        UUID attemptId = null;
        try {
            var output = new ObjectOutputStream(socket.getOutputStream());
            output.flush();
            var input = SafeObjectStreams.input(socket.getInputStream(), properties().maxInboundBytes(),
                    String.class, Product.class, Student.class, Laptop.class, Customer.class, Address.class);
            Object handshakeValue = input.readObject();
            if (!(handshakeValue instanceof String raw)) throw new InvalidClassException("Handshake must be String");
            var handshake = HandshakeParser.parseTcp(raw);
            var challenge = judge.begin(handshake.studentCode(), handshake.qCode(), ProtocolType.TCP_OBJECT);
            attemptId = challenge.attemptId();
            output.writeObject(ObjectPayloads.tcpObject(challenge.payload()));
            output.flush();
            Object answer = input.readObject();
            if (!(answer instanceof Product) && !(answer instanceof Student)
                    && !(answer instanceof Laptop) && !(answer instanceof Customer)
                    && !(answer instanceof Address)) {
                throw new InvalidClassException("Answer must be a supported TCP object");
            }
            judge.submitTcp(attemptId, ObjectPayloads.canonicalTcp((java.io.Serializable) answer),
                    ProtocolType.TCP_OBJECT);
        } catch (SocketTimeoutException exception) {
            fail(attemptId, Verdict.TIMEOUT, "TCP_OBJECT_TIMEOUT"); throw exception;
        } catch (InvalidClassException exception) {
            fail(attemptId, Verdict.PROTOCOL_ERROR, "OBJECT_CLASS_REJECTED"); throw exception;
        } catch (java.io.IOException exception) {
            fail(attemptId, Verdict.DISCONNECTED, "TCP_OBJECT_DISCONNECTED"); throw exception;
        }
    }

    private void fail(UUID attemptId, Verdict verdict, String code) {
        if (attemptId != null) judge.fail(attemptId, verdict, code);
    }
}
