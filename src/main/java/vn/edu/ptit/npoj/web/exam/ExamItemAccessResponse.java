package vn.edu.ptit.npoj.web.exam;

import java.time.Instant;

import vn.edu.ptit.npoj.application.attempt.ExamServerDescriptor;
import vn.edu.ptit.npoj.application.exam.ExamItemAccessResult;

public record ExamItemAccessResponse(
        int position,
        String questionAlias,
        String qCode,
        Instant validUntil,
        String examServer,
        int port,
        String endpoint,
        boolean externalServer
) {
    public static ExamItemAccessResponse from(
            ExamItemAccessResult result,
            ExamServerDescriptor server
    ) {
        return new ExamItemAccessResponse(
                result.target().position(), result.target().questionAlias(),
                result.access().qCode(), result.access().validUntil(),
                server.host(), server.port(), server.endpoint(), server.external()
        );
    }
}
