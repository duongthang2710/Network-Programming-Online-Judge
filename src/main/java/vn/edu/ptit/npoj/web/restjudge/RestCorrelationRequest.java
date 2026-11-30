package vn.edu.ptit.npoj.web.restjudge;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RestCorrelationRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{6,32}") String studentCode,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{8}") String qCode,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{8}") String requestId
) {
}
