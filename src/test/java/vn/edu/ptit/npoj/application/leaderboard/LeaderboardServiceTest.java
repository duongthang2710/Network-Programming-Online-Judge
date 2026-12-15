package vn.edu.ptit.npoj.application.leaderboard;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.leaderboard.LeaderboardRepository;
import vn.edu.ptit.npoj.web.error.ApiException;

class LeaderboardServiceTest {
    private final LeaderboardRepository repository = mock(LeaderboardRepository.class);
    private final Instant now = Instant.parse("2026-12-15T10:00:00Z");
    private final LeaderboardService service = new LeaderboardService(repository, Clock.fixed(now, ZoneOffset.UTC));
    @Test void validatesPaginationAndKeywordBeforeQuerying() {
        assertThatThrownBy(() -> service.practice("", -1, 25)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.practice("", 0, 101)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.practiceUser(UUID.randomUUID(), 0, 0)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.contest(UUID.randomUUID(), "x".repeat(101), 0, 25)).isInstanceOf(ApiException.class);
        verifyNoInteractions(repository);
    }
    @Test void normalizesSearchAndUsesASingleTimeSnapshot() {
        UUID id = UUID.randomUUID();
        service.practice("  ALICE  ", 1, 25);
        verify(repository).practice("alice", 1, 25);
        when(repository.contest(id, "alice", 0, 25, now)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.contest(id, " ALICE ", 0, 25)).isInstanceOf(ApiException.class);
        verify(repository).contest(id, "alice", 0, 25, now);
    }
    @Test void reportsMissingUsersAndContestsAsNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.practiceUser(id, 0, 25)).thenReturn(Optional.empty());
        when(repository.contest(id, "", 0, 25, now)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.practiceUser(id, 0, 25)).isInstanceOf(ApiException.class).hasMessage("Student not found");
        assertThatThrownBy(() -> service.contest(id, "", 0, 25)).isInstanceOf(ApiException.class).hasMessage("Contest not found");
    }
}
