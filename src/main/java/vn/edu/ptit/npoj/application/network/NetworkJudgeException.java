package vn.edu.ptit.npoj.application.network;

public class NetworkJudgeException extends RuntimeException {

    private final String code;

    public NetworkJudgeException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
