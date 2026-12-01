package vn.edu.ptit.npoj.transport.rmi;

import java.rmi.RemoteException;

import RMI.DataService;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class RmiDataServiceAdapter implements DataService {
    private final NetworkJudge judge;
    public RmiDataServiceAdapter(NetworkJudge judge) { this.judge = judge; }

    public Object requestData(String studentCode, String qCode) throws RemoteException {
        try {
            return RmiPayloadCodec.decode(judge.begin(studentCode, qCode, ProtocolType.RMI_DATA).payload());
        } catch (RuntimeException exception) {
            throw new RemoteException("Cannot create RMI data challenge", exception);
        }
    }

    public void submitData(String studentCode, String qCode, Object data) throws RemoteException {
        try {
            judge.submitForCredentials(studentCode, qCode, RmiPayloadCodec.encode(data), ProtocolType.RMI_DATA);
        } catch (RuntimeException exception) {
            throw new RemoteException("Cannot judge RMI data submission", exception);
        }
    }
}
