package vn.edu.ptit.npoj.application.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.edu.ptit.npoj.domain.user.UserAccount;
import vn.edu.ptit.npoj.domain.user.UserAccountRepository;
import vn.edu.ptit.npoj.domain.user.UserStatus;
import vn.edu.ptit.npoj.web.error.ApiException;

class UserRegistrationServiceTest {

    private UserAccountRepository repository;
    private UserRegistrationService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserAccountRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.encode("secret123")).thenReturn("encoded-password");
        when(repository.findByStudentCode("B21DCCN001")).thenReturn(Optional.empty());
        when(repository.create(any())).thenAnswer(invocation -> invocation.getArgument(0));
        Clock clock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);
        service = new UserRegistrationService(repository, encoder, clock);
    }

    @Test
    void normalizesAndCreatesPendingUser() {
        UserAccount account = service.register(new RegisterUserCommand(
                " b21dccn001 ",
                "secret123",
                "  Nguyen Van A  "
        ));

        assertThat(account.studentCode()).isEqualTo("B21DCCN001");
        assertThat(account.passwordHash()).isEqualTo("encoded-password");
        assertThat(account.displayName()).isEqualTo("Nguyen Van A");
        assertThat(account.status()).isEqualTo(UserStatus.PENDING);
        assertThat(account.createdAt()).isEqualTo(Instant.parse("2026-11-30T10:00:00Z"));
        verify(repository).create(account);
    }

    @Test
    void rejectsInvalidStudentCode() {
        assertThatThrownBy(() -> service.register(new RegisterUserCommand(
                "bad-code!",
                "secret123",
                "Valid Name"
        )))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Student code");
    }
}

