package vn.edu.ptit.npoj.transport.rmi;

import java.rmi.RemoteException;

import RMI.CharacterService;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class RmiCharacterServiceAdapter implements CharacterService {
    private final NetworkJudge judge;
    public RmiCharacterServiceAdapter(NetworkJudge judge) { this.judge = judge; }

    public String requestCharacter(String studentCode, String qCode) throws RemoteException {
        try {
            return judge.begin(studentCode, qCode, ProtocolType.RMI_CHARACTER).payload();
        } catch (RuntimeException exception) {
            throw new RemoteException("Cannot create RMI character challenge", exception);
        }
    }

    public void submitCharacter(String studentCode, String qCode, String value) throws RemoteException {
        if (value == null) throw new RemoteException("Character submission is required");
        try {
            judge.submitForCredentials(studentCode, qCode, value, ProtocolType.RMI_CHARACTER);
        } catch (RuntimeException exception) {
            throw new RemoteException("Cannot judge RMI character submission", exception);
        }
    }
}
