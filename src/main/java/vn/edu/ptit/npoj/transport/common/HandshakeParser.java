package vn.edu.ptit.npoj.transport.common;

import java.util.Locale;
import java.util.regex.Pattern;

public final class HandshakeParser {

    private static final Pattern STUDENT_CODE = Pattern.compile("[A-Z0-9]{6,32}");
    private static final Pattern QCODE = Pattern.compile("[A-Za-z0-9]{8}");

    private HandshakeParser() {
    }

    public static StudentHandshake parseTcp(String value) throws TransportProtocolException {
        return parse(value, false);
    }

    public static StudentHandshake parseUdp(String value) throws TransportProtocolException {
        return parse(value, true);
    }

    private static StudentHandshake parse(
            String rawValue,
            boolean requireLeadingSemicolon
    ) throws TransportProtocolException {
        if (rawValue == null) {
            throw invalid();
        }
        String value = rawValue.trim();
        if (requireLeadingSemicolon) {
            if (!value.startsWith(";")) {
                throw invalid();
            }
            value = value.substring(1);
        }
        String[] fields = value.split(";", -1);
        if (fields.length != 2) {
            throw invalid();
        }
        String studentCode = fields[0].trim().toUpperCase(Locale.ROOT);
        String qCode = fields[1].trim();
        if (!STUDENT_CODE.matcher(studentCode).matches() || !QCODE.matcher(qCode).matches()) {
            throw invalid();
        }
        return new StudentHandshake(studentCode, qCode);
    }

    private static TransportProtocolException invalid() {
        return new TransportProtocolException(
                "INVALID_HANDSHAKE",
                "Handshake must contain a valid studentCode and 8-character qCode"
        );
    }
}
