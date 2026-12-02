package vn.edu.ptit.npoj.domain.exam;

import java.util.UUID;

import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

public record ExamSessionItem(
        int position,
        String questionAlias,
        String questionTitle,
        String statementHtml,
        ProtocolType protocolType,
        int points,
        UUID questionAccessId,
        String qCode,
        UUID attemptId,
        Verdict verdict
) { }
