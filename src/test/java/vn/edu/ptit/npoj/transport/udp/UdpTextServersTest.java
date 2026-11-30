package vn.edu.ptit.npoj.transport.udp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import vn.edu.ptit.npoj.application.network.NetworkChallenge;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.transport.support.NetworkPropertiesFixtures;
import vn.edu.ptit.npoj.transport.support.UdpTextReferenceClient;

class UdpTextServersTest {

    @Test
    void dataProfileUsesTwoPhaseRequestIdFlow() throws Exception {
        var judge = mock(NetworkJudge.class);
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.UDP_DATA))
                .thenReturn(new NetworkChallenge(
                        UUID.randomUUID(), "NjMPqAdf",
                        "264,340,630,733,395,954,431,631,650,412",
                        ProtocolType.UDP_DATA
                ));
        var server = new UdpDataServer(
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge
        );
        server.start();
        try {
            String submission = new UdpTextReferenceClient().solveWeighted(
                    "127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY"
            );
            assertThat(submission).isEqualTo("NjMPqAdf;31500");
            verify(judge, timeout(2_000)).submitUdp(
                    "NjMPqAdf", "31500", ProtocolType.UDP_DATA
            );
        } finally {
            server.stop();
        }
    }

    @Test
    void stringProfileUsesSameRequestIdEnvelope() throws Exception {
        var judge = mock(NetworkJudge.class);
        when(judge.begin("B21DCCN001", "Ab3dE7xY", ProtocolType.UDP_STRING))
                .thenReturn(new NetworkChallenge(
                        UUID.randomUUID(), "7Brz6QQA",
                        "REFUND ticket Payment  customer.",
                        ProtocolType.UDP_STRING
                ));
        var server = new UdpStringServer(
                NetworkPropertiesFixtures.enabledOnEphemeralPorts(), judge
        );
        server.start();
        try {
            String submission = new UdpTextReferenceClient().solveSlug(
                    "127.0.0.1", server.boundPort(), "B21DCCN001", "Ab3dE7xY"
            );
            assertThat(submission).isEqualTo(
                    "7Brz6QQA;refund-ticket-payment-customer"
            );
            verify(judge, timeout(2_000)).submitUdp(
                    "7Brz6QQA", "refund-ticket-payment-customer", ProtocolType.UDP_STRING
            );
        } finally {
            server.stop();
        }
    }
}
