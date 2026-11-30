package vn.edu.ptit.npoj.transport.common;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public final class TransportIo {

    private TransportIo() {
    }

    public static String readUtf8UntilIdle(
            Socket socket,
            int maxBytes,
            int operationTimeoutMillis,
            int idleTimeoutMillis
    ) throws IOException, TransportProtocolException {
        var input = socket.getInputStream();
        var buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[Math.min(512, maxBytes)];
        socket.setSoTimeout(operationTimeoutMillis);
        while (true) {
            try {
                int read = input.read(chunk);
                if (read < 0) {
                    break;
                }
                if (buffer.size() + read > maxBytes) {
                    throw new TransportProtocolException(
                            "PAYLOAD_TOO_LARGE", "Inbound payload exceeds configured limit"
                    );
                }
                buffer.write(chunk, 0, read);
                socket.setSoTimeout(idleTimeoutMillis);
            } catch (SocketTimeoutException exception) {
                if (buffer.size() == 0) {
                    throw exception;
                }
                break;
            }
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(buffer.toByteArray()))
                    .toString();
        } catch (java.nio.charset.CharacterCodingException exception) {
            throw new TransportProtocolException("INVALID_UTF8", "Payload is not valid UTF-8");
        }
    }

    public static String readLineLimited(BufferedReader reader, int maxCharacters)
            throws IOException, TransportProtocolException {
        var line = new StringBuilder();
        while (true) {
            int value = reader.read();
            if (value < 0 || value == '\n') {
                break;
            }
            if (value != '\r') {
                line.append((char) value);
            }
            if (line.length() > maxCharacters) {
                throw new TransportProtocolException(
                        "PAYLOAD_TOO_LARGE", "Inbound line exceeds configured limit"
                );
            }
        }
        return line.toString();
    }
}
