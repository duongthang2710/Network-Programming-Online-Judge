package vn.edu.ptit.npoj.transport.udp;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class UdpStringServer extends UdpTextServer {

    public UdpStringServer(NetworkProperties properties, NetworkJudge judge) {
        super(
                properties,
                judge,
                ProtocolType.UDP_STRING,
                properties.udpStringPort(),
                "udp-string"
        );
    }
}
