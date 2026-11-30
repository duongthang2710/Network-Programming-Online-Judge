package vn.edu.ptit.npoj.application.attempt;

import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;

@Service
public class AttemptExpirationService {

    private static final Logger log = LoggerFactory.getLogger(AttemptExpirationService.class);

    private final AttemptRepository repository;
    private final Clock clock;

    public AttemptExpirationService(AttemptRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Scheduled(
            fixedDelayString = "${app.attempt.expiration-scan-interval:30s}",
            initialDelayString = "${app.attempt.expiration-scan-interval:30s}"
    )
    @Transactional
    public int expireOverdue() {
        var now = clock.instant();
        var expiredIds = repository.expireOverdue(now);
        expiredIds.forEach(attemptId -> repository.appendEvent(
                attemptId, "LIFECYCLE", "ATTEMPT_EXPIRED", now
        ));
        if (!expiredIds.isEmpty()) {
            log.info("Expired overdue attempts count={}", expiredIds.size());
        }
        return expiredIds.size();
    }
}
