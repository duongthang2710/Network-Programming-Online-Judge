package vn.edu.ptit.npoj.transport.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class HandshakeParserTest {

    @Test
    void parsesAndNormalizesTcpAndUdpHandshakes() throws Exception {
        assertThat(HandshakeParser.parseTcp(" b21dccn001;Ab3dE7xY "))
                .isEqualTo(new StudentHandshake("B21DCCN001", "Ab3dE7xY"));
        assertThat(HandshakeParser.parseUdp(";b21dccn001;Ab3dE7xY"))
                .isEqualTo(new StudentHandshake("B21DCCN001", "Ab3dE7xY"));
    }

    @Test
    void rejectsMissingUdpPrefixAndExtraFields() {
        assertThatThrownBy(() -> HandshakeParser.parseUdp("B21DCCN001;Ab3dE7xY"))
                .isInstanceOf(TransportProtocolException.class);
        assertThatThrownBy(() -> HandshakeParser.parseTcp("B21DCCN001;Ab3dE7xY;extra"))
                .isInstanceOf(TransportProtocolException.class);
    }
}
