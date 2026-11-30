package vn.edu.ptit.npoj.web.restjudge;

import tools.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RestMethodSubmitRequest(
        @NotBlank String studentCode,
        @NotBlank String qCode,
        @NotNull JsonNode answer
) {
}
