package vn.edu.ptit.npoj.transport.rmi;

import java.io.Serializable;
import java.rmi.RemoteException;

import RMI.ObjectService;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class RmiObjectServiceAdapter implements ObjectService {
    private final NetworkJudge judge;
    public RmiObjectServiceAdapter(NetworkJudge judge) { this.judge = judge; }

    public Serializable requestObject(String studentCode, String qCode) throws RemoteException {
        try {
            return RmiObjectPayloads.decode(judge.begin(studentCode, qCode, ProtocolType.RMI_OBJECT).payload());
        } catch (RuntimeException exception) {
            throw new RemoteException("Cannot create RMI object challenge", exception);
        }
    }

    public void submitObject(String studentCode, String qCode, Serializable object) throws RemoteException {
        try {
            judge.submitForCredentials(studentCode, qCode, RmiObjectPayloads.encode(object), ProtocolType.RMI_OBJECT);
        } catch (RuntimeException exception) {
            throw new RemoteException("Cannot judge RMI object submission", exception);
        }
    }
}
