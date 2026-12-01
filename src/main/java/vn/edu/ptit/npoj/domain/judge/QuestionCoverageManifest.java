package vn.edu.ptit.npoj.domain.judge;

import java.util.List;

public record QuestionCoverageManifest(int schemaVersion, List<QuestionCoverageEntry> questions) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public QuestionCoverageManifest {
        questions = questions == null ? List.of() : List.copyOf(questions);
    }
}
