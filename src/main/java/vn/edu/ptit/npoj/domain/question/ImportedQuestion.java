package vn.edu.ptit.npoj.domain.question;

import java.util.UUID;

public record ImportedQuestion(
        UUID id,
        UUID sourceId,
        int currentVersion,
        String currentChecksum
) {
}
