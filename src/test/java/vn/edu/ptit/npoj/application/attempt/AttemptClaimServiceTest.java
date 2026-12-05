package vn.edu.ptit.npoj.application.attempt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;
import vn.edu.ptit.npoj.web.error.ApiException;

class AttemptClaimServiceTest {

    @Test
    void hashesAndAtomicallyClaimsRuntimeCode() {
        var repository = mock(AttemptRepository.class);
        var hasher = new RuntimeQCodeHasher();
        var now = Instant.parse("2026-11-30T10:00:00Z");
        var attempt = mock(Attempt.class);
        when(repository.claimByStudentCodeAndQCodeHash(
                "B21DCCN001", hasher.hash("Ab3dE7xY"), now
        )).thenReturn(Optional.of(attempt));

        var result = new AttemptClaimService(
                repository,
                hasher,
                Clock.fixed(now, ZoneOffset.UTC)
        ).claim(" b21dccn001 ", "Ab3dE7xY");

        assertThat(result).isSameAs(attempt);
        verify(repository).appendEvent(
                attempt.id(), "HANDSHAKE", "RUNTIME_QCODE_CLAIMED", now
        );
    }

    @Test
    void returnsSameSafeErrorForUsedOrInvalidCode() {
        var service = new AttemptClaimService(
                mock(AttemptRepository.class),
                new RuntimeQCodeHasher(),
                Clock.systemUTC()
        );

        assertThatThrownBy(() -> service.claim("B21DCCN001", "invalid!"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("invalid or expired");
    }

    @Test
    void createsAndClaimsAFreshAttemptWhenTheStableCodeIsRunAgain() {
        var repository = mock(AttemptRepository.class);
        var factory = mock(StableAttemptFactory.class);
        var hasher = new RuntimeQCodeHasher();
        var now = Instant.parse("2026-11-30T10:00:00Z");
        var attempt = mock(Attempt.class);
        String hash = hasher.hash("Ab3dE7xY");
        when(repository.claimByStudentCodeAndQCodeHash("B21DCCN001", hash, now))
                .thenReturn(Optional.empty());
        when(factory.createAndClaim("B21DCCN001", hash, now)).thenReturn(Optional.of(attempt));
        var service = new AttemptClaimService(repository, hasher,
                Clock.fixed(now, ZoneOffset.UTC), factory);

        assertThat(service.claim("B21DCCN001", "Ab3dE7xY")).isSameAs(attempt);
        verify(factory).createAndClaim("B21DCCN001", hash, now);
        verify(repository).appendEvent(attempt.id(), "HANDSHAKE", "RUNTIME_QCODE_CLAIMED", now);
    }
}
