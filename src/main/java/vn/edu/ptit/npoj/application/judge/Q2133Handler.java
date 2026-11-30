package vn.edu.ptit.npoj.application.judge;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q2133Handler implements QuestionHandler {
    public String alias() { return "Q2133"; }
    public ProtocolType protocolType() { return ProtocolType.GRPC_OBJECT; }

    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        List<String> required = List.of("NET101", "PRJ301", "SWE201");
        List<String> completed = new ArrayList<>(required);
        if (random.nextBoolean()) completed.remove(random.nextInt(completed.size()));
        double gpa = PhaseFourValues.round2(random.nextDouble(1.5, 4.0));
        double minGpa = PhaseFourValues.round2(random.nextDouble(2.0, 3.2));
        List<String> missing = required.stream().filter(course -> !completed.contains(course)).sorted().toList();
        double gap = PhaseFourValues.round2(Math.max(0, minGpa - gpa));
        boolean eligible = missing.isEmpty() && gap == 0;
        String payload = String.format(Locale.ROOT,
                "{\"studentId\":\"SV%d\",\"completedCourses\":%s,\"requiredCourses\":%s,\"gpa\":%.2f,\"minGpa\":%.2f}",
                random.nextInt(10_000, 100_000), json(completed), json(required), gpa, minGpa);
        return new GeneratedChallenge(payload,
                eligible + "|" + String.join(",", missing) + "|" + PhaseFourValues.decimal(gap));
    }

    private static String json(List<String> values) {
        return values.stream().map(value -> "\"" + value + "\"")
                .collect(java.util.stream.Collectors.joining(",", "[", "]"));
    }

    public Verdict judge(String expected, String submitted) {
        if (submitted == null || submitted.split("\\|", -1).length != 3) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
