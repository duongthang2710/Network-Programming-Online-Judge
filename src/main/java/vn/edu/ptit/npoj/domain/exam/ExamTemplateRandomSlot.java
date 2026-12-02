package vn.edu.ptit.npoj.domain.exam;

public record ExamTemplateRandomSlot(
        int position,
        ExamQuestionRandomFilter filter,
        int points
) {
}
