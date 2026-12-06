package vn.edu.ptit.npoj.application.attempt;

import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.edu.ptit.npoj.application.question.QuestionCatalogService;
import vn.edu.ptit.npoj.config.AttemptProperties;
import vn.edu.ptit.npoj.domain.attempt.Attempt;
import vn.edu.ptit.npoj.domain.attempt.AttemptRepository;
import vn.edu.ptit.npoj.domain.attempt.AttemptHistoryPage;
import vn.edu.ptit.npoj.domain.attempt.QuestionAttemptCommunication;
import vn.edu.ptit.npoj.domain.attempt.AttemptState;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class AttemptService {

    private static final int QCODE_GENERATION_ATTEMPTS = 3;

    private final QuestionCatalogService questionCatalogService;
    private final AttemptRepository repository;
    private final AttemptCreationService creationService;
    private final RuntimeQCodeGenerator qCodeGenerator;
    private final RuntimeQCodeHasher qCodeHasher;
    private final AttemptProperties properties;
    private final Clock clock;

    public AttemptService(
            QuestionCatalogService questionCatalogService,
            AttemptRepository repository,
            AttemptCreationService creationService,
            RuntimeQCodeGenerator qCodeGenerator,
            RuntimeQCodeHasher qCodeHasher,
            AttemptProperties properties,
            Clock clock
    ) {
        this.questionCatalogService = questionCatalogService;
        this.repository = repository;
        this.creationService = creationService;
        this.qCodeGenerator = qCodeGenerator;
        this.qCodeHasher = qCodeHasher;
        this.properties = properties;
        this.clock = clock;
    }

    public StartAttemptResult start(UUID userId, String questionAlias) {
        var question = questionCatalogService.getByAlias(questionAlias);
        if (question.supportStatus() == QuestionSupportStatus.DISABLED) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "QUESTION_DISABLED",
                    "Question is temporarily unavailable"
            );
        }

        var now = clock.instant();
        for (int attemptNumber = 0; attemptNumber < QCODE_GENERATION_ATTEMPTS; attemptNumber++) {
            String qCode = qCodeGenerator.generate();
            var attempt = new Attempt(
                    UUID.randomUUID(),
                    userId,
                    question.versionId(),
                    qCodeHasher.hash(qCode),
                    AttemptState.TOKEN_ISSUED,
                    null,
                    qCodeGenerator.nextSeed(),
                    now,
                    now,
                    now.plus(properties.ttl()),
                    null,
                    0
            );
            try {
                creationService.createWithEvent(attempt, now);
                return new StartAttemptResult(attempt, qCode);
            } catch (DuplicateKeyException exception) {
                if (attemptNumber == QCODE_GENERATION_ATTEMPTS - 1) {
                    throw new ApiException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "QCODE_GENERATION_FAILED",
                            "Could not allocate a runtime question code"
                    );
                }
            }
        }
        throw new IllegalStateException("Unreachable qCode generation state");
    }

    public Attempt get(UUID userId, UUID attemptId) {
        return repository.findByIdAndUserId(attemptId, userId).orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "ATTEMPT_NOT_FOUND",
                "Attempt does not exist"
        ));
    }

    public AttemptHistoryPage history(UUID userId, int page, int size) {
        return repository.findHistoryByUserId(userId, page, size);
    }

    public java.util.List<QuestionAttemptCommunication> practiceCommunications(
            UUID userId,
            String questionAlias,
            int limit
    ) {
        questionCatalogService.getByAlias(questionAlias);
        return repository.findPracticeCommunications(userId, questionAlias, limit);
    }

    public Set<String> acceptedPracticeQuestionAliases(
            UUID userId,
            List<String> questionAliases
    ) {
        if (questionAliases.isEmpty()) {
            return Set.of();
        }
        return repository.findAcceptedPracticeQuestionAliases(userId, questionAliases);
    }

    public Set<String> attemptedPracticeQuestionAliases(
            UUID userId,
            List<String> questionAliases
    ) {
        if (questionAliases.isEmpty()) {
            return Set.of();
        }
        return repository.findAttemptedPracticeQuestionAliases(userId, questionAliases);
    }
}
