package vn.edu.ptit.npoj.domain.question;

import java.util.List;

public record QuestionPage(
        List<QuestionSummary> content,
        int page,
        int size,
        long totalElements
) {
    public int totalPages() {
        return size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    }
}
