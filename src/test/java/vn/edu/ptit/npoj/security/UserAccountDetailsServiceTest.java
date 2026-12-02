package vn.edu.ptit.npoj.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserAccountRepository;
import vn.edu.ptit.npoj.domain.user.UserRole;
import vn.edu.ptit.npoj.domain.user.UserStatus;

class UserAccountDetailsServiceTest {

    @Test
    void loadsNormalizedStudentCodeAndMapsRole() {
        var repository = mock(UserAccountRepository.class);
        var account = new UserAccount(
                UUID.randomUUID(),
                "B21DCCN001",
                "hash",
                "Nguyen Van A",
                UserRole.ADMIN,
                UserStatus.ACTIVE,
                Instant.EPOCH,
                Instant.EPOCH
        );
        when(repository.findByStudentCode("B21DCCN001")).thenReturn(Optional.of(account));

        var principal = (JudgePrincipal) new UserAccountDetailsService(repository)
                .loadUserByUsername(" b21dccn001 ");

        assertThat(principal.userId()).isEqualTo(account.id());
        assertThat(principal.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
        assertThat(principal.isEnabled()).isTrue();
    }

    @Test
    void pendingAccountIsNotEnabledForLogin() {
        var account = new UserAccount(
                UUID.randomUUID(),
                "B21DCCN002",
                "hash",
                "Pending User",
                UserRole.USER,
                UserStatus.PENDING,
                Instant.EPOCH,
                Instant.EPOCH
        );

        assertThat(JudgePrincipal.from(account).isEnabled()).isFalse();
    }
}
