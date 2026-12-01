package vn.edu.ptit.npoj.transport.soap;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import SOAP.DataService;
import jakarta.jws.WebService;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
@WebService(
        endpointInterface = "SOAP.DataService",
        serviceName = "DataService",
        portName = "DataServicePort",
        targetNamespace = DataService.NAMESPACE
)
public class SoapDataServiceAdapter implements DataService {
    private static final Set<ProtocolType> PROTOCOLS =
            Set.of(ProtocolType.SOAP_DATA, ProtocolType.WS_DATA);
    private static final String DOUBLE = "DOUBLE:";
    private final NetworkJudge judge;

    public SoapDataServiceAdapter(NetworkJudge judge) {
        this.judge = judge;
    }

    @Override
    public List<Integer> getData(String studentCode, String qCode) {
        return Arrays.stream(begin(studentCode, qCode).payload().split(","))
                .map(Integer::valueOf).toList();
    }

    @Override
    public double getDataDouble(String studentCode, String qCode) {
        String payload = begin(studentCode, qCode).payload();
        if (!payload.startsWith(DOUBLE)) {
            throw new IllegalArgumentException("Expected a double SOAP challenge");
        }
        return Double.parseDouble(payload.substring(DOUBLE.length()));
    }

    @Override
    public String submitDataInt(String studentCode, String qCode, int sum) {
        return submit(studentCode, qCode, Integer.toString(sum));
    }

    @Override
    public String submitDataString(String studentCode, String qCode, String data) {
        return submit(studentCode, qCode, data);
    }

    @Override
    public String submitDataStringArray(String studentCode, String qCode, List<String> data) {
        return submit(studentCode, qCode, data.stream()
                .collect(java.util.stream.Collectors.joining(",", "[", "]")));
    }

    @Override
    public String submitDataIntArray(String studentCode, String qCode, List<Integer> data) {
        return submit(studentCode, qCode, data.stream().map(Object::toString)
                .collect(java.util.stream.Collectors.joining(",", "[", "]")));
    }

    private String submit(String studentCode, String qCode, String answer) {
        Verdict verdict = judge.submitForCredentialsOneOf(studentCode, qCode, answer, PROTOCOLS);
        // Keeps older single-protocol test doubles and embedded integrations source-compatible.
        if (verdict == null) {
            verdict = judge.submitForCredentials(
                    studentCode, qCode, answer, ProtocolType.SOAP_DATA);
        }
        return verdict == Verdict.ACCEPTED ? "AC" : "WA";
    }

    private NetworkChallenge begin(String studentCode, String qCode) {
        NetworkChallenge challenge = judge.beginOneOf(studentCode, qCode, PROTOCOLS);
        return challenge != null ? challenge
                : judge.begin(studentCode, qCode, ProtocolType.SOAP_DATA);
    }
}
