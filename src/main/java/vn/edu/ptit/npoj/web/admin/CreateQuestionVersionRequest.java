package vn.edu.ptit.npoj.web.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

public record CreateQuestionVersionRequest(
        @NotBlank @Size(max = 200_000) String statementHtml,
        @NotNull QuestionSupportStatus supportStatus
) { }
