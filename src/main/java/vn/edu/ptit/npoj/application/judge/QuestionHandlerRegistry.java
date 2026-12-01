package vn.edu.ptit.npoj.application.judge;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;

@Component
public class QuestionHandlerRegistry {

    private final Map<String, QuestionHandler> handlers;

    @Autowired
    public QuestionHandlerRegistry(List<QuestionHandler> handlers, QuestionHandlerRuntime runtime) {
        this(runtime.load(handlers));
    }

    public QuestionHandlerRegistry(List<QuestionHandler> handlers) {
        this.handlers = handlers.stream().collect(Collectors.toUnmodifiableMap(
                QuestionHandler::alias,
                Function.identity()
        ));
    }

    public QuestionHandler require(String alias) {
        var handler = handlers.get(alias);
        if (handler == null) {
            throw new IllegalArgumentException("Question handler is unavailable: " + alias);
        }
        return handler;
    }

    public List<QuestionHandler> all() {
        return List.copyOf(handlers.values());
    }
}
