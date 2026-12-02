package vn.edu.ptit.npoj.application.question;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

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
    private static final Set<String> PROTOCOL_FAMILIES = Arrays.stream(ProtocolType.values())
            .map(type -> type.name().split("_", 2)[0])
            .collect(Collectors.toUnmodifiableSet());

    private final QuestionCatalogRepository repository;

    public QuestionCatalogService(QuestionCatalogRepository repository) {
        this.repository = repository;
    }

    public QuestionPage search(
            String rawKeyword,
            String rawProtocolFamily,
            String rawProtocolType,
            String rawLevel,
            int page,
            int size
    ) {
        String keyword = normalizeKeyword(rawKeyword);
        String protocolFamily = parseProtocolFamily(rawProtocolFamily);
        ProtocolType protocolType = parseProtocolType(rawProtocolType);
        String level = parseLevel(rawLevel);
        if (protocolType != null && protocolFamily != null
                && !protocolType.name().equals(protocolFamily)
                && !protocolType.name().startsWith(protocolFamily + "_")) {
            throw invalidFilter("Protocol type does not belong to protocol family");
        }
        return repository.search(keyword, protocolFamily, protocolType, level, page, size);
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

    private String parseProtocolFamily(String rawProtocolFamily) {
        if (rawProtocolFamily == null || rawProtocolFamily.isBlank()) {
            return null;
        }
        String family = rawProtocolFamily.trim().toUpperCase(Locale.ROOT);
        if (!PROTOCOL_FAMILIES.contains(family)) {
            throw invalidFilter("Unknown protocol family");
        }
        return family;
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
