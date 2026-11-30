package vn.edu.ptit.npoj.transport.support;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;

public class TcpNioReferenceClient {
    public String solve(String host, int port, String studentCode, String qCode) throws Exception {
        try (var channel = SocketChannel.open(new InetSocketAddress(host, port))) {
            writeFragmented(channel, studentCode + ";" + qCode);
            String joined = read(channel) + read(channel) + read(channel);
            String answer = "len=" + joined.length() + ";checksum=" + joined.chars().sum() % 100_000;
            writeFragmented(channel, answer);
            return answer;
        }
    }

    private static void writeFragmented(SocketChannel channel, String value) throws Exception {
        byte[] body = value.getBytes(StandardCharsets.UTF_8);
        var frame = ByteBuffer.allocate(4 + body.length).putInt(body.length).put(body).flip();
        while (frame.hasRemaining()) {
            int limit = frame.limit();
            frame.limit(frame.position() + 1);
            while (frame.hasRemaining()) channel.write(frame);
            frame.limit(limit);
        }
    }

    private static String read(SocketChannel channel) throws Exception {
        var header = ByteBuffer.allocate(4);
        readFully(channel, header);
        header.flip();
        int length = header.getInt();
        var body = ByteBuffer.allocate(length);
        readFully(channel, body);
        return new String(body.array(), StandardCharsets.UTF_8);
    }

    private static void readFully(SocketChannel channel, ByteBuffer target) throws Exception {
        while (target.hasRemaining()) if (channel.read(target) < 0) throw new java.io.EOFException();
    }
}
