package vn.edu.ptit.npoj.application.exam;

import vn.edu.ptit.npoj.domain.attempt.QuestionAccess;
import vn.edu.ptit.npoj.domain.exam.ExamAccessTarget;

public record ExamItemAccessResult(
        ExamAccessTarget target,
        QuestionAccess access
) { }
