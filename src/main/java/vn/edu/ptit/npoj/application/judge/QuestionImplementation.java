package vn.edu.ptit.npoj.application.judge;

import java.util.Set;

import vn.edu.ptit.npoj.domain.judge.QuestionCoverageEntry;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

public interface QuestionImplementation {
    String key();

    Set<ProtocolType> supportedProtocols();

    QuestionHandler create(QuestionCoverageEntry entry);
}
