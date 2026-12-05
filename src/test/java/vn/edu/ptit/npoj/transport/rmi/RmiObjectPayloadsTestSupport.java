package vn.edu.ptit.npoj.transport.rmi;

import java.io.Serializable;

public final class RmiObjectPayloadsTestSupport {
    private RmiObjectPayloadsTestSupport() {
    }

    public static Serializable decode(String payload) {
        return RmiObjectPayloads.decode(payload);
    }
}
