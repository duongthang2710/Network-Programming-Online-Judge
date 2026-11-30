package vn.edu.ptit.npoj.transport.common;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public final class FrameCodec {
    private FrameCodec() {
    }

    public static String readUtf8(InputStream source, int maxBytes) throws IOException, TransportProtocolException {
        var input = new DataInputStream(source);
        int length = input.readInt();
        if (length < 0 || length > maxBytes) {
            throw new TransportProtocolException("INVALID_FRAME_LENGTH", "Frame length is outside configured limit");
        }
        byte[] bytes = input.readNBytes(length);
        if (bytes.length != length) throw new EOFException("Incomplete frame body");
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (java.nio.charset.CharacterCodingException exception) {
            throw new TransportProtocolException("INVALID_UTF8", "Frame body is not valid UTF-8");
        }
    }

    public static void writeUtf8(OutputStream target, String value, int maxBytes) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > maxBytes) throw new IOException("Outbound frame exceeds configured limit");
        var output = new DataOutputStream(target);
        output.writeInt(bytes.length);
        output.write(bytes);
        output.flush();
    }
}
