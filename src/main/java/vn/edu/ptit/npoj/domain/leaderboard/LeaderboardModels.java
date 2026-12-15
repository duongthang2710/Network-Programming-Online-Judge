package vn.edu.ptit.npoj.domain.leaderboard;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class LeaderboardModels {
    private LeaderboardModels() { }
    public record Page<T>(List<T> content, int page, int size, long totalElements) {
        public Page { content = List.copyOf(content); }
    }
    public record PracticeRow(long rank, UUID userId, String studentCode, String displayName,
            long solvedCount, long attemptedCount, long submissions, long acceptedSubmissions,
            Instant lastAcceptedAt) { }
    public record SolvedQuestion(String alias, String title, String protocolType, String level,
            long submissions, Instant firstAcceptedAt, Instant lastAcceptedAt) { }
    public record Breakdown(String label, long solvedCount) { }
    public record PracticeDetail(PracticeRow user, List<Breakdown> protocols, List<Breakdown> levels,
            Page<SolvedQuestion> solvedQuestions) { }
    public record ContestSummary(UUID id, String code, String title, boolean active, long participantCount) { }
    public record ContestProblem(int position, String alias, String title, int points,
            long submissions, long wrongAttempts, Instant acceptedAt) { }
    public record ContestRow(long rank, UUID userId, String studentCode, String displayName, UUID sessionId,
            String state, Instant startedAt, Instant finishedAt, long score, long totalPoints,
            long solvedCount, long penaltySeconds, List<ContestProblem> problems) { }
    public record ContestBoard(ContestSummary contest, Page<ContestRow> standings) { }
}
