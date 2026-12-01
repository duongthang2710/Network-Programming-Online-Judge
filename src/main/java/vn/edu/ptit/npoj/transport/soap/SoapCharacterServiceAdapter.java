package vn.edu.ptit.npoj.transport.soap;

import java.util.List;
import java.util.Set;

import SOAP.CharacterService;
import jakarta.jws.WebService;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
@WebService(endpointInterface = "SOAP.CharacterService", serviceName = "CharacterService",
        portName = "CharacterServicePort", targetNamespace = CharacterService.NAMESPACE)
public class SoapCharacterServiceAdapter implements CharacterService {
    private static final Set<ProtocolType> PROTOCOLS =
            Set.of(ProtocolType.SOAP_CHARACTER, ProtocolType.WS_CHARACTER);
    private final NetworkJudge judge;

    public SoapCharacterServiceAdapter(NetworkJudge judge) { this.judge = judge; }

    @Override public String requestString(String studentCode, String qCode) {
        return SoapPayloadCodec.string(judge.beginOneOf(studentCode, qCode, PROTOCOLS).payload());
    }

    @Override public List<String> requestStringArray(String studentCode, String qCode) {
        return SoapPayloadCodec.stringArray(judge.beginOneOf(studentCode, qCode, PROTOCOLS).payload());
    }

    @Override public List<Integer> requestCharacter(String studentCode, String qCode) {
        return SoapPayloadCodec.characterArray(judge.beginOneOf(studentCode, qCode, PROTOCOLS).payload());
    }

    @Override public String submitString(String studentCode, String qCode, String data) {
        return submit(studentCode, qCode, data);
    }

    @Override public String submitStringArray(String studentCode, String qCode, List<String> data) {
        return submit(studentCode, qCode, SoapPayloadCodec.encodeStrings(data));
    }

    @Override public String submitCharacterCharArray(
            String studentCode, String qCode, List<Integer> data) {
        return submit(studentCode, qCode, SoapPayloadCodec.encodeIntegers(data));
    }

    private String submit(String studentCode, String qCode, String answer) {
        Verdict verdict = judge.submitForCredentialsOneOf(studentCode, qCode, answer, PROTOCOLS);
        return verdict == Verdict.ACCEPTED ? "AC" : "WA";
    }
}
