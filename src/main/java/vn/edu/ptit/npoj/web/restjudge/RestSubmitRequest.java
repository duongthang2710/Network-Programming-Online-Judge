package vn.edu.ptit.npoj.web.restjudge;

import tools.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record RestSubmitRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{6,32}") String studentCode,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{8}") String qCode,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{8}") String requestId,
        @NotNull JsonNode answer
) {
}
