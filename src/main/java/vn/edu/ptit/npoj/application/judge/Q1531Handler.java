package vn.edu.ptit.npoj.application.judge;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1531Handler extends AbstractSensitiveLogHandler {
    public Q1531Handler() { super("Q1531", ProtocolType.TCP_CHARACTER); }
}
