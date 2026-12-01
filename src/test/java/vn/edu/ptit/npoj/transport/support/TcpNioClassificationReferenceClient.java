package vn.edu.ptit.npoj.transport.support;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public final class TcpNioClassificationReferenceClient {
    public String solve(String host, int port, String studentCode, String qCode) throws Exception {
        try (var channel = SocketChannel.open(new InetSocketAddress(host, port))) {
            write(channel, studentCode + ";" + qCode);
            String records = read(channel) + read(channel);
            var groups = new LinkedHashMap<String, List<String>>();
            List.of("OK", "FAIL", "RETRY").forEach(status -> groups.put(status, new ArrayList<>()));
            for (String record : records.split("\\|")) {
                String[] fields = record.split(",");
                groups.get(fields[2]).add(fields[0]);
            }
            String answer = groups.entrySet().stream()
                    .map(entry -> entry.getKey() + "=" + String.join(",", entry.getValue()))
                    .collect(java.util.stream.Collectors.joining(";"));
            write(channel, answer);
            return answer;
        }
    }

    private static void write(SocketChannel channel, String value) throws Exception {
        byte[] body = value.getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = ByteBuffer.allocate(4 + body.length).putInt(body.length).put(body).flip();
        while (buffer.hasRemaining()) channel.write(buffer);
    }

    private static String read(SocketChannel channel) throws Exception {
        ByteBuffer header = ByteBuffer.allocate(4);
        readFully(channel, header);
        int length = header.flip().getInt();
        ByteBuffer body = ByteBuffer.allocate(length);
        readFully(channel, body);
        return new String(body.array(), StandardCharsets.UTF_8);
    }

    private static void readFully(SocketChannel channel, ByteBuffer buffer) throws Exception {
        while (buffer.hasRemaining()) if (channel.read(buffer) < 0) throw new java.io.EOFException();
    }
}
