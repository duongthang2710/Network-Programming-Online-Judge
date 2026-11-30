package vn.edu.ptit.npoj.application.attempt;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;

@Service
public class AttemptCreationService {

    private final AttemptRepository repository;

    public AttemptCreationService(AttemptRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void createWithEvent(Attempt attempt, Instant occurredAt) {
        repository.create(attempt);
        repository.appendEvent(
                attempt.id(), "LIFECYCLE", "ATTEMPT_TOKEN_ISSUED", occurredAt
        );
    }
}
