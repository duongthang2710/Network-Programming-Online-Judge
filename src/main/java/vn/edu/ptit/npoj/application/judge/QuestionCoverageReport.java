package vn.edu.ptit.npoj.application.judge;

import java.util.List;
import java.util.Map;

import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

public record QuestionCoverageReport(
        int sourceQuestions,
        Map<QuestionSupportStatus, Long> statusCounts,
        List<CoverageIssue> issues
) {
    public QuestionCoverageReport {
        statusCounts = Map.copyOf(statusCounts);
        issues = List.copyOf(issues);
    }

    public boolean complete() {
        return issues.isEmpty()
                && statusCounts.getOrDefault(QuestionSupportStatus.SUPPORTED, 0L) == sourceQuestions;
    }
}
