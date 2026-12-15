package vn.edu.ptit.npoj.application.leaderboard;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.domain.leaderboard.LeaderboardRepository;
import vn.edu.ptit.npoj.domain.leaderboard.LeaderboardModels.*;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class LeaderboardService {
    private final LeaderboardRepository repository;
    private final Clock clock;
    public LeaderboardService(LeaderboardRepository repository, Clock clock) { this.repository = repository; this.clock = clock; }
    public Page<PracticeRow> practice(String keyword, int page, int size) {
        validate(page, size); return repository.practice(keyword(keyword), page, size);
    }
    public PracticeDetail practiceUser(UUID userId, int page, int size) {
        validate(page, size);
        return repository.practiceUser(userId, page, size).orElseThrow(() -> missing("USER_NOT_FOUND", "Student not found"));
    }
    public List<ContestSummary> contests() { return repository.contests(); }
    public ContestBoard contest(UUID contestId, String keyword, int page, int size) {
        validate(page, size);
        return repository.contest(contestId, keyword(keyword), page, size, clock.instant())
                .orElseThrow(() -> missing("CONTEST_NOT_FOUND", "Contest not found"));
    }
    private void validate(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ApiException(HttpStatus.BAD_REQUEST,
                "INVALID_LEADERBOARD_PAGE", "Page must be non-negative and size must be between 1 and 100");
    }
    private String keyword(String value) {
        if (value == null || value.isBlank()) return "";
        if (value.length() > 100) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_LEADERBOARD_FILTER", "Keyword is too long");
        return value.trim().toLowerCase(java.util.Locale.ROOT);
    }
    private ApiException missing(String code, String message) { return new ApiException(HttpStatus.NOT_FOUND, code, message); }
}
