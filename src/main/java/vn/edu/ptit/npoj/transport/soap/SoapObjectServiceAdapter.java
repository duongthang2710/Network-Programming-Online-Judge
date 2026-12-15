package vn.edu.ptit.npoj.transport.soap;

import java.util.List;
import java.util.Set;

import SOAP.Customer;
import SOAP.ObjectService;
import SOAP.ProductY;
import jakarta.jws.WebService;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
@WebService(endpointInterface = "SOAP.ObjectService", serviceName = "ObjectService",
        portName = "ObjectServicePort", targetNamespace = ObjectService.NAMESPACE)
public class SoapObjectServiceAdapter implements ObjectService {
    private static final Set<ProtocolType> PROTOCOLS =
            Set.of(ProtocolType.SOAP_OBJECT, ProtocolType.WS_OBJECT);
    private final NetworkJudge judge;

    public SoapObjectServiceAdapter(NetworkJudge judge) { this.judge = judge; }

    String requestPtit(String studentCode, String qCode) {
        return judge.begin(studentCode, qCode, ProtocolType.WS_OBJECT).payload();
    }

    void submitPtit(String studentCode, String qCode, String data) {
        judge.submitForCredentials(studentCode, qCode, data, ProtocolType.WS_OBJECT);
    }

    @Override public ProductY requestProductY(String studentCode, String qCode) {
        return SoapPayloadCodec.product(judge.beginOneOf(studentCode, qCode, PROTOCOLS).payload());
    }

    @Override public String submitProductY(String studentCode, String qCode, ProductY data) {
        return submit(studentCode, qCode, SoapPayloadCodec.encode(data));
    }

    @Override public List<Customer> requestListCustomer(String studentCode, String qCode) {
        return SoapPayloadCodec.customers(judge.beginOneOf(studentCode, qCode, PROTOCOLS).payload());
    }

    @Override public String submitListCustomer(
            String studentCode, String qCode, List<Customer> data) {
        return submit(studentCode, qCode, SoapPayloadCodec.encodeCustomers(data));
    }

    private String submit(String studentCode, String qCode, String answer) {
        Verdict verdict = judge.submitForCredentialsOneOf(studentCode, qCode, answer, PROTOCOLS);
        return verdict == Verdict.ACCEPTED ? "AC" : "WA";
    }
}
