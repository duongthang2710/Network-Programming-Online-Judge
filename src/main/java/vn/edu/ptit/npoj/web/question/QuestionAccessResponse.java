package vn.edu.ptit.npoj.web.question;

import java.time.Instant;

import vn.edu.ptit.npoj.application.attempt.ExamServerDescriptor;
import vn.edu.ptit.npoj.domain.attempt.QuestionAccess;

public record QuestionAccessResponse(
        String qCode,
        String scopeType,
        Instant validUntil,
        String examServer,
        int port,
        String endpoint,
        boolean externalServer
) {
    public static QuestionAccessResponse from(QuestionAccess access, ExamServerDescriptor server) {
        return new QuestionAccessResponse(
                access.qCode(), access.scopeType(), access.validUntil(),
                server.host(), server.port(), server.endpoint(), server.external()
        );
    }
}
