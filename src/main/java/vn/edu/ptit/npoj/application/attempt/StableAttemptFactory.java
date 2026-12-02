package vn.edu.ptit.npoj.application.attempt;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import vn.edu.ptit.npoj.config.AttemptProperties;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;
import vn.edu.ptit.npoj.domain.attempt.QuestionAccessRepository;

@Service
public class StableAttemptFactory {
    private final QuestionAccessRepository accessRepository;
    private final AttemptRepository attemptRepository;
    private final AttemptCreationService creationService;
    private final RuntimeQCodeGenerator generator;
    private final AttemptProperties properties;
    private final Clock clock;

    public StableAttemptFactory(
            QuestionAccessRepository accessRepository,
            AttemptRepository attemptRepository,
            AttemptCreationService creationService,
            RuntimeQCodeGenerator generator,
            AttemptProperties properties,
            Clock clock
    ) {
        this.accessRepository = accessRepository;
        this.attemptRepository = attemptRepository;
        this.creationService = creationService;
        this.generator = generator;
        this.properties = properties;
        this.clock = clock;
    }

    public Optional<Attempt> createAndClaim(
            String studentCode, String qCodeHash, Instant requestedAt
    ) {
        var access = accessRepository.findValidByCredentials(studentCode, qCodeHash, requestedAt);
        if (access.isEmpty()) return Optional.empty();
        var granted = access.orElseThrow();
        Instant deadline = requestedAt.plus(properties.ttl());
        if (granted.validUntil() != null && deadline.isAfter(granted.validUntil())) {
            deadline = granted.validUntil();
        }
        if (!deadline.isAfter(requestedAt)) return Optional.empty();

        var attempt = new Attempt(
                UUID.randomUUID(), granted.userId(), granted.questionVersionId(), qCodeHash,
                AttemptState.TOKEN_ISSUED, null, generator.nextSeed(), requestedAt,
                requestedAt, deadline, null, 0
        );
        creationService.createWithEvent(attempt, clock.instant());
        return attemptRepository.claimByStudentCodeAndQCodeHash(
                studentCode, qCodeHash, requestedAt);
    }
}
