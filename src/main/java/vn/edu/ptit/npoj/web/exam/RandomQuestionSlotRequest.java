package vn.edu.ptit.npoj.web.exam;

import jakarta.validation.constraints.Size;

public record RandomQuestionSlotRequest(
        @Size(max = 20) String protocolFamily,
        @Size(max = 40) String protocolType
) {
}
