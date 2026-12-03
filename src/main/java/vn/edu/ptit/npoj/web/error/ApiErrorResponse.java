package vn.edu.ptit.npoj.web.error;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        String requestId,
        String path,
        Map<String, String> fieldErrors
) {
}

