package vn.edu.ptit.npoj.transport.rmi;

import java.nio.charset.StandardCharsets;
import java.rmi.RemoteException;
import java.util.Arrays;

import RMI.ByteService;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class RmiByteServiceAdapter implements ByteService {
    private final NetworkJudge judge;

    public RmiByteServiceAdapter(NetworkJudge judge) {
        this.judge = judge;
    }

    @Override
    public byte[] requestData(String studentCode, String qCode) throws RemoteException {
        try {
            return Arrays.stream(judge.begin(studentCode, qCode, ProtocolType.RMI_BYTE).payload().split(","))
                    .mapToInt(Integer::parseInt).collect(
                            () -> new java.io.ByteArrayOutputStream(),
                            (output, value) -> output.write(value),
                            (left, right) -> left.writeBytes(right.toByteArray())
                    ).toByteArray();
        } catch (RuntimeException exception) {
            throw new RemoteException("Cannot create RMI byte challenge", exception);
        }
    }

    @Override
    public void submitData(String studentCode, String qCode, byte[] data) throws RemoteException {
        if (data == null) throw new RemoteException("Submission data is required");
        try {
            judge.submitForCredentials(studentCode, qCode,
                    new String(data, StandardCharsets.UTF_8), ProtocolType.RMI_BYTE);
        } catch (RuntimeException exception) {
            throw new RemoteException("Cannot judge RMI byte submission", exception);
        }
    }
}
