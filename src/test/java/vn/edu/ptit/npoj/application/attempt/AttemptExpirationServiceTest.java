package vn.edu.ptit.npoj.application.attempt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;

class AttemptExpirationServiceTest {

    @Test
    void closesExpiredAttemptsAndAppendsAuditEvents() {
        var repository = mock(AttemptRepository.class);
        var now = Instant.parse("2026-11-30T10:00:00Z");
        var first = UUID.randomUUID();
        var second = UUID.randomUUID();
        when(repository.expireOverdue(now)).thenReturn(List.of(first, second));
        var service = new AttemptExpirationService(
                repository,
                Clock.fixed(now, ZoneOffset.UTC)
        );

        assertThat(service.expireOverdue()).isEqualTo(2);
        verify(repository).appendEvent(first, "LIFECYCLE", "ATTEMPT_EXPIRED", now);
        verify(repository).appendEvent(second, "LIFECYCLE", "ATTEMPT_EXPIRED", now);
    }
}
