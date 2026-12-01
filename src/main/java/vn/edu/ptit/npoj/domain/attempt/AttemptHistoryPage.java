package vn.edu.ptit.npoj.domain.attempt;

import java.util.List;

public record AttemptHistoryPage(
        List<AttemptHistoryItem> content,
        int page,
        int size,
        long totalElements
) {
    public AttemptHistoryPage {
        content = List.copyOf(content);
    }

    public int totalPages() {
        return size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    }
}
