package vn.edu.ptit.npoj.web.question;

import java.util.List;

import vn.edu.ptit.npoj.domain.question.QuestionPage;
import vn.edu.ptit.npoj.domain.question.QuestionSummary;

public record QuestionPageResponse(
        List<QuestionSummary> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    static QuestionPageResponse from(QuestionPage result) {
        return new QuestionPageResponse(
                result.content(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }
}
