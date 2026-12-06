package vn.edu.ptit.npoj.web.question;

import java.util.UUID;

import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSummary;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

public record QuestionListItemResponse(
        UUID id,
        int code,
        String alias,
        String title,
        ProtocolType protocolType,
        String level,
        QuestionSupportStatus supportStatus,
        String qCode,
        boolean attempted,
        boolean accepted
) {
    static QuestionListItemResponse from(
            QuestionSummary question,
            String qCode,
            boolean attempted,
            boolean accepted
    ) {
        return new QuestionListItemResponse(
                question.id(),
                question.code(),
                question.alias(),
                question.title(),
                question.protocolType(),
                question.level(),
                question.supportStatus(),
                qCode,
                attempted,
                accepted
        );
    }
}
