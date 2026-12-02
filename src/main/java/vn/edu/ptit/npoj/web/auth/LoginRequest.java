package vn.edu.ptit.npoj.web.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 32) String studentCode,
        @NotBlank @Size(max = 72) String password
) {
}
