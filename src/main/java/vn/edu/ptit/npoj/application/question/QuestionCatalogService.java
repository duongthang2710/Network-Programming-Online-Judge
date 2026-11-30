package vn.edu.ptit.npoj.application.question;

import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionCatalogRepository;
import vn.edu.ptit.npoj.domain.question.QuestionDetail;
import vn.edu.ptit.npoj.domain.question.QuestionPage;
import vn.edu.ptit.npoj.web.error.ApiException;

@Service
public class QuestionCatalogService {

    private static final Set<String> LEVELS = Set.of("EASY", "MEDIUM", "HARD");

    private final QuestionCatalogRepository repository;

    public QuestionCatalogService(QuestionCatalogRepository repository) {
        this.repository = repository;
    }

    public QuestionPage search(
            String rawKeyword,
            String rawProtocolType,
            String rawLevel,
            int page,
            int size
    ) {
        String keyword = normalizeKeyword(rawKeyword);
        ProtocolType protocolType = parseProtocolType(rawProtocolType);
        String level = parseLevel(rawLevel);
        return repository.search(keyword, protocolType, level, page, size);
    }

    public QuestionDetail getByAlias(String rawAlias) {
        String alias = rawAlias.trim().toUpperCase(Locale.ROOT);
        return repository.findPublicByAlias(alias).orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "QUESTION_NOT_FOUND",
                "Question does not exist or is not public"
        ));
    }

    private String normalizeKeyword(String rawKeyword) {
        if (rawKeyword == null || rawKeyword.isBlank()) {
            return null;
        }
        String keyword = rawKeyword.trim().toLowerCase(Locale.ROOT);
        if (keyword.length() > 100) {
            throw invalidFilter("Keyword cannot exceed 100 characters");
        }
        return keyword;
    }

    private ProtocolType parseProtocolType(String rawProtocolType) {
        if (rawProtocolType == null || rawProtocolType.isBlank()) {
            return null;
        }
        try {
            return ProtocolType.valueOf(rawProtocolType.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw invalidFilter("Unknown protocol type");
        }
    }

    private String parseLevel(String rawLevel) {
        if (rawLevel == null || rawLevel.isBlank()) {
            return null;
        }
        String level = rawLevel.trim().toUpperCase(Locale.ROOT);
        if (!LEVELS.contains(level)) {
            throw invalidFilter("Level must be EASY, MEDIUM, or HARD");
        }
        return level;
    }

    private ApiException invalidFilter(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_QUESTION_FILTER", message);
    }
}
