package vn.edu.ptit.npoj.application.judge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1562Handler implements QuestionHandler {
    public String alias() { return "Q1562"; }
    public ProtocolType protocolType() { return ProtocolType.TCP_NIO; }

    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        String records = IntStream.range(0, random.nextInt(6, 13))
                .mapToObj(index -> (300 + index) + ",op" + index + ","
                        + List.of("OK", "FAIL", "RETRY").get(random.nextInt(3)))
                .collect(Collectors.joining("|"));
        int split = records.length() / 2;
        Map<String, List<String>> ids = new LinkedHashMap<>();
        List.of("OK", "FAIL", "RETRY").forEach(status -> ids.put(status, new ArrayList<>()));
        for (String record : records.split("\\|")) {
            String[] fields = record.split(",");
            ids.get(fields[2]).add(fields[0]);
        }
        String expected = ids.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + String.join(",", entry.getValue()))
                .collect(Collectors.joining(";"));
        return new GeneratedChallenge(records.substring(0, split) + Q1561Handler.FRAME_SEPARATOR
                + records.substring(split), expected);
    }

    public Verdict judge(String expected, String submitted) {
        if (submitted == null || !submitted.matches("OK=[^;]*;FAIL=[^;]*;RETRY=[^;]*")) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expected, submitted);
    }
}
