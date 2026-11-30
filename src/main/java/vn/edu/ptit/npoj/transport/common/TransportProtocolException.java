package vn.edu.ptit.npoj.transport.common;

public class TransportProtocolException extends Exception {

    private final String code;

    public TransportProtocolException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
