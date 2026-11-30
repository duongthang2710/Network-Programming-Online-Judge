package vn.edu.ptit.npoj.web.auth;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String studentCode,
        @NotBlank String password
) {
}
