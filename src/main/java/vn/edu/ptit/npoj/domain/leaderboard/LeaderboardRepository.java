package vn.edu.ptit.npoj.domain.leaderboard;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.ptit.npoj.domain.leaderboard.LeaderboardModels.*;

public interface LeaderboardRepository {
    Page<PracticeRow> practice(String keyword, int page, int size);
    Optional<PracticeDetail> practiceUser(UUID userId, int page, int size);
    List<ContestSummary> contests();
    Optional<ContestBoard> contest(UUID contestId, String keyword, int page, int size, Instant now);
}
