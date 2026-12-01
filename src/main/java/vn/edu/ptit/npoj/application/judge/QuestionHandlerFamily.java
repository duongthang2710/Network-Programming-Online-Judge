package vn.edu.ptit.npoj.application.judge;

import java.util.Collection;

import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

public interface QuestionHandlerFamily {
    String name();

    Collection<QuestionHandler> handlers();
}
