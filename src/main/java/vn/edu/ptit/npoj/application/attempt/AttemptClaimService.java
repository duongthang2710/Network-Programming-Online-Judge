package vn.edu.ptit.npoj.application.attempt;

import java.time.Clock;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class AttemptClaimService {

    private static final Pattern QCODE = Pattern.compile("[A-Za-z0-9]{8}");

    private final AttemptRepository repository;
    private final RuntimeQCodeHasher hasher;
    private final Clock clock;
    private final StableAttemptFactory stableAttemptFactory;

    @Autowired
    public AttemptClaimService(
            AttemptRepository repository,
            RuntimeQCodeHasher hasher,
            Clock clock,
            StableAttemptFactory stableAttemptFactory
    ) {
        this.repository = repository;
        this.hasher = hasher;
        this.clock = clock;
        this.stableAttemptFactory = stableAttemptFactory;
    }

    AttemptClaimService(
            AttemptRepository repository,
            RuntimeQCodeHasher hasher,
            Clock clock
    ) {
        this(repository, hasher, clock, null);
    }

    @Transactional
    public Attempt claim(String rawStudentCode, String rawQCode) {
        String studentCode = rawStudentCode == null
                ? ""
                : rawStudentCode.trim().toUpperCase(Locale.ROOT);
        String qCode = rawQCode == null ? "" : rawQCode.trim();
        if (studentCode.isBlank() || !QCODE.matcher(qCode).matches()) {
            throw rejected();
        }

        var now = clock.instant();
        String qCodeHash = hasher.hash(qCode);
        var attempt = repository.claimByStudentCodeAndQCodeHash(
                studentCode,
                qCodeHash,
                now
        ).or(() -> stableAttemptFactory == null
                ? java.util.Optional.empty()
                : stableAttemptFactory.createAndClaim(studentCode, qCodeHash, now))
                .orElseThrow(this::rejected);
        repository.appendEvent(
                attempt.id(), "HANDSHAKE", "RUNTIME_QCODE_CLAIMED", now
        );
        return attempt;
    }

    private ApiException rejected() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "ATTEMPT_CLAIM_REJECTED",
                "Student code or question code is invalid or expired"
        );
    }
}
