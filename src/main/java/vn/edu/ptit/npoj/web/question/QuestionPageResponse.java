package vn.edu.ptit.npoj.web.question;

import java.util.List;

import vn.edu.ptit.npoj.domain.question.QuestionPage;

public record QuestionPageResponse(
        List<QuestionListItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    static QuestionPageResponse from(
            QuestionPage result,
            List<QuestionListItemResponse> content
    ) {
        return new QuestionPageResponse(
                content,
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }
}
