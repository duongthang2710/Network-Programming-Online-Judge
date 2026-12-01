package vn.edu.ptit.npoj.web.attempt;

import java.util.List;

import vn.edu.ptit.npoj.domain.attempt.AttemptHistoryItem;
import vn.edu.ptit.npoj.domain.attempt.AttemptHistoryPage;

public record AttemptHistoryResponse(
        List<AttemptHistoryItem> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    static AttemptHistoryResponse from(AttemptHistoryPage page) {
        return new AttemptHistoryResponse(
                page.content(), page.page(), page.size(), page.totalElements(), page.totalPages());
    }
}
