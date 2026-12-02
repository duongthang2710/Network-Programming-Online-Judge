package vn.edu.ptit.npoj.application.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserAccountRepository;
import vn.edu.ptit.npoj.domain.user.UserRole;
import vn.edu.ptit.npoj.domain.user.UserStatus;
import vn.edu.ptit.npoj.web.error.ApiException;

class AdminUserServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-02T10:00:00Z");
    private final UUID userId = UUID.randomUUID();
    private final UUID reviewerId = UUID.randomUUID();
    private UserAccountRepository repository;
    private AdminUserService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserAccountRepository.class);
        service = new AdminUserService(
                repository,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void approvesPendingStudentAndRecordsReviewer() {
        UserAccount pending = account(userId, UserRole.USER, UserStatus.PENDING);
        UserAccount active = account(userId, UserRole.USER, UserStatus.ACTIVE);
        when(repository.findById(userId)).thenReturn(Optional.of(pending));
        when(repository.updateStudentStatus(
                userId, UserStatus.PENDING, UserStatus.ACTIVE, NOW
        )).thenReturn(Optional.of(active));

        assertThat(service.approve(userId, reviewerId).status()).isEqualTo(UserStatus.ACTIVE);

        verify(repository).recordStatusReview(
                userId, reviewerId, UserStatus.PENDING, UserStatus.ACTIVE, NOW
        );
    }

    @Test
    void neverChangesAdministratorThroughStudentEndpoint() {
        when(repository.findById(userId)).thenReturn(Optional.of(
                account(userId, UserRole.ADMIN, UserStatus.ACTIVE)
        ));

        assertThatThrownBy(() -> service.disable(userId, reviewerId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Administrator");
        verify(repository, never()).updateStudentStatus(
                userId, UserStatus.ACTIVE, UserStatus.DISABLED, NOW
        );
    }

    private UserAccount account(UUID id, UserRole role, UserStatus status) {
        return new UserAccount(
                id,
                role == UserRole.ADMIN ? "ADMIN001" : "B23DCCN001",
                "hash",
                "Test User",
                role,
                status,
                NOW.minusSeconds(60),
                NOW
        );
    }
}
