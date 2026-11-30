package vn.edu.ptit.npoj.application.judge;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.SplittableRandom;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1631Handler implements QuestionHandler {
    public String alias() { return "Q1631"; }
    public ProtocolType protocolType() { return ProtocolType.UDP_OBJECT; }
    public GeneratedChallenge generate(long seed) {
        var random = new SplittableRandom(seed);
        String id = "EMP" + random.nextInt(1_000, 10_000);
        String name = "nGUYEN vAN " + (char) ('a' + random.nextInt(26));
        double salary = PhaseFourValues.round2(random.nextDouble(500, 4_000));
        String date = LocalDate.of(2018 + random.nextInt(7), 1 + random.nextInt(12), 1 + random.nextInt(28)).toString();
        String prefix = id + "|";
        String payload = prefix + PhaseFourValues.encode(name) + "|" + PhaseFourValues.decimal(salary) + "|" + date;
        String expected = prefix + PhaseFourValues.encode(titleCase(name)) + "|" + PhaseFourValues.decimal(PhaseFourValues.round2(salary * 1.08)) + "|" + date;
        return new GeneratedChallenge(payload, expected);
    }
    static String titleCase(String value) {
        return Arrays.stream(value.trim().toLowerCase().split("\\s+"))
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        if (submittedAnswer == null || submittedAnswer.split("\\|", -1).length != 4) return Verdict.FORMAT_ERROR;
        return ExactTextJudge.compare(expectedAnswer, submittedAnswer);
    }
}
