package vn.edu.ptit.npoj.application.judge;

import java.util.Objects;
import java.util.function.LongFunction;
import java.util.regex.Pattern;

import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.judge.AnswerComparator;
import vn.edu.ptit.npoj.domain.judge.GeneratedChallenge;
import vn.edu.ptit.npoj.domain.judge.QuestionHandler;
import vn.edu.ptit.npoj.domain.judge.SeedMixer;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

public final class DeclarativeQuestionHandler implements QuestionHandler {
    private static final Pattern ALIAS = Pattern.compile("(?:JNP-\\d+|Q\\d{4})");

    private final String alias;
    private final ProtocolType protocolType;
    private final LongFunction<GeneratedChallenge> generator;
    private final AnswerComparator comparator;

    public DeclarativeQuestionHandler(
            String alias,
            ProtocolType protocolType,
            LongFunction<GeneratedChallenge> generator,
            AnswerComparator comparator
    ) {
        if (alias == null || !ALIAS.matcher(alias).matches()) {
            throw new IllegalArgumentException("Invalid question alias: " + alias);
        }
        this.alias = alias;
        this.protocolType = Objects.requireNonNull(protocolType, "protocolType");
        this.generator = Objects.requireNonNull(generator, "generator");
        this.comparator = Objects.requireNonNull(comparator, "comparator");
    }

    @Override
    public String alias() {
        return alias;
    }

    @Override
    public ProtocolType protocolType() {
        return protocolType;
    }

    @Override
    public GeneratedChallenge generate(long seed) {
        GeneratedChallenge challenge = generator.apply(SeedMixer.mix(seed, alias));
        if (challenge == null || challenge.payload() == null || challenge.payload().isBlank()
                || challenge.expectedAnswer() == null) {
            throw new IllegalStateException("Generator returned an invalid challenge for " + alias);
        }
        return challenge;
    }

    @Override
    public Verdict judge(String expectedAnswer, String submittedAnswer) {
        return comparator.compare(expectedAnswer, submittedAnswer);
    }
}
