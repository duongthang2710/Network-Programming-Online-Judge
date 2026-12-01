package vn.edu.ptit.npoj.domain.exam;

import java.util.UUID;

public record ExamTemplate(
        UUID id,
        String code,
        String title,
        int durationSeconds,
        String reviewPolicy,
        int questionCount,
        int totalPoints
) { }
