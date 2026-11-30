package vn.edu.ptit.npoj.transport.udp;

import org.springframework.stereotype.Component;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.config.NetworkProperties;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Component
public class UdpDataServer extends UdpTextServer {

    public UdpDataServer(NetworkProperties properties, NetworkJudge judge) {
        super(
                properties,
                judge,
                ProtocolType.UDP_DATA,
                properties.udpDataPort(),
                "udp-data"
        );
    }
}
