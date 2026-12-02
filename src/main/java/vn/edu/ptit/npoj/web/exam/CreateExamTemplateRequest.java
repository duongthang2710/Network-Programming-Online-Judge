package vn.edu.ptit.npoj.web.exam;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CreateExamTemplateRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{3,40}") String code,
        @NotBlank @Size(max = 200) String title,
        @Min(60) @Max(14_400) int durationSeconds,
        @NotBlank String reviewPolicy,
        String selectionMode,
        @Size(max = 100) List<@NotBlank String> questionAliases,
        @Size(max = 5) List<@NotNull @Valid RandomQuestionSlotRequest> randomSlots,
        @Min(1) @Max(100) int pointsEach
) {
    public CreateExamTemplateRequest {
        questionAliases = questionAliases == null ? List.of() : List.copyOf(questionAliases);
        randomSlots = randomSlots == null ? List.of() : List.copyOf(randomSlots);
    }
}
