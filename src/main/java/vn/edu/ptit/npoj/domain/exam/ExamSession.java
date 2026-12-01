package vn.edu.ptit.npoj.domain.exam;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ExamSession(
        UUID id,
        UUID templateId,
        String templateTitle,
        String state,
        String reviewPolicy,
        Instant startedAt,
        Instant deadlineAt,
        Instant finishedAt,
        int score,
        int totalPoints,
        boolean reviewAllowed,
        List<ExamSessionItem> items
) {
    public ExamSession { items = List.copyOf(items); }
}
