package vn.edu.ptit.npoj.application.judge;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1552Handler extends AbstractSensitiveLogHandler {
    public Q1552Handler() { super("Q1552", ProtocolType.TCP_GZIP); }
}
