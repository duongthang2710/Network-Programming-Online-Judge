package vn.edu.ptit.npoj.application.judge;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class Q2111Handler extends Q2011Handler {
    @Override public String alias() { return "Q2111"; }
    @Override public ProtocolType protocolType() { return ProtocolType.GRPC_DATA; }
}
