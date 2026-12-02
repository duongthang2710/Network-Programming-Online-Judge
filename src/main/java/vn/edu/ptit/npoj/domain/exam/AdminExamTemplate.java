package vn.edu.ptit.npoj.domain.exam;

import java.util.List;
import java.util.UUID;

public record AdminExamTemplate(
        UUID id,
        String code,
        String title,
        int durationSeconds,
        String reviewPolicy,
        int questionCount,
        int totalPoints,
        String selectionMode,
        List<String> questionAliases,
        List<ExamTemplateRandomSlot> randomSlots,
        int pointsEach
) {
    public AdminExamTemplate {
        questionAliases = List.copyOf(questionAliases);
        randomSlots = List.copyOf(randomSlots);
    }
}
