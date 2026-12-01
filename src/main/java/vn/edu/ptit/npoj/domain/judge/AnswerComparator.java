package vn.edu.ptit.npoj.domain.judge;

import vn.edu.ptit.npoj.domain.attempt.Verdict;

@FunctionalInterface
public interface AnswerComparator {
    Verdict compare(String expectedAnswer, String submittedAnswer);
}
