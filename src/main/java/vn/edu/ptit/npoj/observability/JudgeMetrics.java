package vn.edu.ptit.npoj.observability;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class JudgeMetrics {
    private final MeterRegistry meterRegistry;

    public JudgeMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void challenge(ProtocolType protocolType, boolean reused) {
        meterRegistry.counter(
                "npoj.judge.challenges",
                "protocol", protocolType.name(),
                "reused", Boolean.toString(reused)
        ).increment();
    }

    public void verdict(ProtocolType protocolType, Verdict verdict) {
        meterRegistry.counter(
                "npoj.judge.verdicts",
                "protocol", protocolType.name(),
                "verdict", verdict.name()
        ).increment();
    }
}
