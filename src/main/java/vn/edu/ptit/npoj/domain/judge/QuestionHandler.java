package vn.edu.ptit.npoj.domain.judge;

import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

public interface QuestionHandler {

    String alias();

    ProtocolType protocolType();

    GeneratedChallenge generate(long seed);

    Verdict judge(String expectedAnswer, String submittedAnswer);
}
