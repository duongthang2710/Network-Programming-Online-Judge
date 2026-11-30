package vn.edu.ptit.npoj.transport.soap;

import java.util.Arrays;
import java.util.List;

import SOAP.DataService;
import jakarta.jws.WebService;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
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
    private final NetworkJudge judge;

    public SoapDataServiceAdapter(NetworkJudge judge) {
        this.judge = judge;
    }

    @Override
    public List<Integer> getData(String studentCode, String qCode) {
        return Arrays.stream(judge.begin(studentCode, qCode, ProtocolType.SOAP_DATA).payload().split(","))
                .map(Integer::valueOf).toList();
    }

    @Override
    public String submitDataInt(String studentCode, String qCode, int sum) {
        Verdict verdict = judge.submitForCredentials(
                studentCode, qCode, Integer.toString(sum), ProtocolType.SOAP_DATA
        );
        return verdict == Verdict.ACCEPTED ? "AC" : "WA";
    }
}
