package vn.edu.ptit.npoj.application.judge;

import vn.edu.ptit.npoj.domain.attempt.Verdict;

final class ExactTextJudge {

    private ExactTextJudge() {
    }

    static Verdict compare(String expected, String submitted) {
        if (submitted == null) {
            return Verdict.FORMAT_ERROR;
        }
        String normalized = submitted.trim();
        if (normalized.isEmpty() || normalized.length() > 4096) {
            return Verdict.FORMAT_ERROR;
        }
        return expected.equals(normalized) ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
    }
}
