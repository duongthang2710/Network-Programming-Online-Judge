package vn.edu.ptit.npoj.application.attempt;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.application.question.QuestionCatalogService;
import vn.edu.ptit.npoj.domain.attempt.QuestionAccess;
import vn.edu.ptit.npoj.domain.attempt.QuestionAccessRepository;
import vn.edu.ptit.npoj.domain.exam.ExamAccessTarget;
import vn.edu.ptit.npoj.domain.question.QuestionSummary;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class QuestionAccessService {
    private static final int GENERATION_ATTEMPTS = 5;
    private static final String PRACTICE_SCOPE = "PRACTICE";

    private final QuestionCatalogService questionCatalogService;
    private final QuestionAccessRepository repository;
    private final RuntimeQCodeGenerator generator;
    private final RuntimeQCodeHasher hasher;
    private final Clock clock;

    public QuestionAccessService(
            QuestionCatalogService questionCatalogService,
            QuestionAccessRepository repository,
            RuntimeQCodeGenerator generator,
            RuntimeQCodeHasher hasher,
            Clock clock
    ) {
        this.questionCatalogService = questionCatalogService;
        this.repository = repository;
        this.generator = generator;
        this.hasher = hasher;
        this.clock = clock;
    }

    @Transactional
    public QuestionAccess practice(UUID userId, String alias) {
        var question = questionCatalogService.getByAlias(alias);
        return getOrCreate(userId, question.versionId(), "PRACTICE", PRACTICE_SCOPE, null);
    }

    @Transactional
    public List<QuestionAccess> practices(UUID userId, List<QuestionSummary> questions) {
        return questions.stream()
                .map(question -> getOrCreate(
                        userId,
                        question.versionId(),
                        "PRACTICE",
                        PRACTICE_SCOPE,
                        null
                ))
                .toList();
    }

    @Transactional
    public QuestionAccess exam(UUID userId, ExamAccessTarget target) {
        String scopeKey = "EXAM:" + target.sessionId() + ":" + target.position();
        return getOrCreate(userId, target.questionVersionId(), "EXAM", scopeKey, target.deadlineAt());
    }

    private QuestionAccess getOrCreate(
            UUID userId,
            UUID questionVersionId,
            String scopeType,
            String scopeKey,
            Instant validUntil
    ) {
        var existing = repository.find(userId, questionVersionId, scopeKey);
        if (existing.isPresent()) return existing.orElseThrow();

        Instant now = clock.instant();
        for (int attempt = 0; attempt < GENERATION_ATTEMPTS; attempt++) {
            String qCode = generator.generate();
            var access = new QuestionAccess(
                    UUID.randomUUID(), userId, questionVersionId, scopeType, scopeKey,
                    qCode, hasher.hash(qCode), validUntil, now
            );
            try {
                return repository.create(access);
            } catch (DuplicateKeyException exception) {
                var concurrent = repository.find(userId, questionVersionId, scopeKey);
                if (concurrent.isPresent()) return concurrent.orElseThrow();
            }
        }
        throw new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "QCODE_ALLOCATION_FAILED",
                "Could not allocate a stable question code"
        );
    }
}
