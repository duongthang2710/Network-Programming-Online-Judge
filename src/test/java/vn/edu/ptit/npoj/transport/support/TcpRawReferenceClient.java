package vn.edu.ptit.npoj.transport.support;

import java.io.ByteArrayOutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class TcpRawReferenceClient {

    public int solve(String host, int port, String studentCode, String qCode) throws Exception {
        try (var socket = new Socket(host, port)) {
            socket.setSoTimeout(500);
            socket.getOutputStream().write(
                    (studentCode + ";" + qCode).getBytes(StandardCharsets.UTF_8)
            );
            socket.getOutputStream().flush();

            String payload = readUntilIdle(socket);
            int checksum = Arrays.stream(payload.split(","))
                    .mapToInt(Integer::parseInt)
                    .sum() & 0xff;
            socket.getOutputStream().write(
                    Integer.toString(checksum).getBytes(StandardCharsets.UTF_8)
            );
            socket.getOutputStream().flush();
            return checksum;
        }
    }

    private String readUntilIdle(Socket socket) throws Exception {
        var bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[512];
        while (true) {
            try {
                int read = socket.getInputStream().read(buffer);
                if (read < 0) {
                    break;
                }
                bytes.write(buffer, 0, read);
            } catch (SocketTimeoutException exception) {
                break;
            }
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
