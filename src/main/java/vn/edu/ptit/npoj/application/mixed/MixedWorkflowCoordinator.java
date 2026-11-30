package vn.edu.ptit.npoj.application.mixed;

import java.time.Clock;

import MIXED.Product;
import org.springframework.stereotype.Service;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.NetworkAttemptRepository;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Service
public class MixedWorkflowCoordinator {
    private final NetworkJudge judge;
    private final NetworkAttemptRepository repository;
    private final Clock clock;

    public MixedWorkflowCoordinator(NetworkJudge judge, NetworkAttemptRepository repository, Clock clock) {
        this.judge = judge; this.repository = repository; this.clock = clock;
    }

    public Product start(String studentCode, String qCode) {
        var challenge = judge.begin(studentCode, qCode, ProtocolType.MIXED);
        String[] fields = fields(challenge.payload());
        var product = new Product();
        product.setStudentCode(studentCode); product.setQCode(qCode);
        product.setRequestId(challenge.requestId()); product.setProfile(fields[0]);
        product.setId(fields[1]); product.setCode(fields[2]);
        return product;
    }

    public String exchange(String requestId, String id, String code, String transport) {
        var challenge = repository.findReusableChallengeByRequestId(
                requestId, ProtocolType.MIXED, clock.instant()).orElseThrow(
                () -> new IllegalArgumentException("Mixed workflow is unavailable or expired"));
        String[] fields = fields(challenge.payload());
        if (!fields[0].endsWith(transport) || !fields[1].equals(id) || !fields[2].equals(code))
            throw new IllegalArgumentException("Mixed workflow transport or product mismatch");
        return fields[3];
    }

    public void order(Product product) {
        judge.submitCorrelated(product.getStudentCode(), product.getQCode(), product.getRequestId(),
                Integer.toString(product.getDiscount()), ProtocolType.MIXED);
    }

    private static String[] fields(String payload) {
        String[] fields = payload.split("\\|", -1);
        if (fields.length != 4) throw new IllegalStateException("Invalid mixed challenge payload");
        return fields;
    }
}
