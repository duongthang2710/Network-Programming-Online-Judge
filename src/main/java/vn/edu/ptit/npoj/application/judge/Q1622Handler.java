package vn.edu.ptit.npoj.application.judge;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q1622Handler extends AbstractSensitiveLogHandler {
    public Q1622Handler() { super("Q1622", ProtocolType.UDP_STRING); }
}
