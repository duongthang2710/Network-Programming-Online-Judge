package vn.edu.ptit.npoj.web.attempt;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StartAttemptRequest(@NotBlank @Size(max = 64) String questionAlias) {
}
