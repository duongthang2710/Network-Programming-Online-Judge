package vn.edu.ptit.npoj.application.question;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.npoj.domain.question.AdminQuestionRepository;
import vn.edu.ptit.npoj.domain.question.AdminQuestionVersion;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class AdminQuestionService {
    private final AdminQuestionRepository repository;
    private final Clock clock;

    public AdminQuestionService(AdminQuestionRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public List<AdminQuestionVersion> versions(String rawAlias) {
        String alias = alias(rawAlias);
        List<AdminQuestionVersion> versions = repository.findVersions(alias);
        if (versions.isEmpty()) throw notFound();
        return versions;
    }

    public AdminQuestionVersion version(String rawAlias, int version) {
        return repository.findVersion(alias(rawAlias), version).orElseThrow(this::notFound);
    }

    @Transactional
    public AdminQuestionVersion createDraft(
            String rawAlias, String statementHtml, QuestionSupportStatus supportStatus
    ) {
        String alias = alias(rawAlias);
        UUID questionId = repository.lockQuestionId(alias).orElseThrow(this::notFound);
        int version = repository.nextVersion(questionId);
        UUID versionId = UUID.randomUUID();
        repository.insertDraft(
                versionId, questionId, version, checksum(statementHtml), statementHtml,
                supportStatus, clock.instant());
        return repository.findVersion(alias, version).orElseThrow(this::notFound);
    }

    @Transactional
    public AdminQuestionVersion publish(String rawAlias, int version) {
        String alias = alias(rawAlias);
        AdminQuestionVersion selected = repository.findVersion(alias, version)
                .orElseThrow(this::notFound);
        repository.lockQuestionId(alias).orElseThrow(this::notFound);
        repository.publish(selected.questionId(), selected.versionId(), clock.instant());
        return repository.findVersion(alias, version).orElseThrow(this::notFound);
    }

    private String alias(String rawAlias) {
        if (rawAlias == null || rawAlias.isBlank()) throw notFound();
        return rawAlias.trim().toUpperCase(Locale.ROOT);
    }

    private String checksum(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "QUESTION_VERSION_NOT_FOUND",
                "Question or version does not exist");
    }
}
