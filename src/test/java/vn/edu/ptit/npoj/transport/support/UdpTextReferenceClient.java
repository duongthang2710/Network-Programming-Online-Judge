package vn.edu.ptit.npoj.transport.support;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

public final class UdpTextReferenceClient {

    public String solveWeighted(
            String host,
            int port,
            String studentCode,
            String qCode
    ) throws Exception {
        return exchange(host, port, studentCode, qCode, payload -> {
            int[] values = Arrays.stream(payload.split(","))
                    .mapToInt(Integer::parseInt)
                    .toArray();
            long checksum = 0;
            for (int index = 0; index < values.length; index++) {
                checksum = (checksum + (long) (index + 1) * values[index]) % 100_000;
            }
            return Long.toString(checksum);
        });
    }

    public String solveSlug(
            String host,
            int port,
            String studentCode,
            String qCode
    ) throws Exception {
        return exchange(host, port, studentCode, qCode, payload -> payload
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .trim()
                .replaceAll(" +", "-"));
    }

    private String exchange(
            String host,
            int port,
            String studentCode,
            String qCode,
            java.util.function.Function<String, String> solver
    ) throws Exception {
        try (var socket = new DatagramSocket()) {
            socket.setSoTimeout(2_000);
            var address = InetAddress.getByName(host);
            send(socket, address, port, ";" + studentCode + ";" + qCode);
            byte[] responseBuffer = new byte[4096];
            var response = new DatagramPacket(responseBuffer, responseBuffer.length);
            socket.receive(response);
            String message = new String(
                    response.getData(), response.getOffset(), response.getLength(),
                    StandardCharsets.UTF_8
            );
            int separator = message.indexOf(';');
            String requestId = message.substring(0, separator);
            String answer = solver.apply(message.substring(separator + 1));
            send(socket, address, port, requestId + ";" + answer);
            return requestId + ";" + answer;
        }
    }

    private void send(
            DatagramSocket socket,
            InetAddress address,
            int port,
            String value
    ) throws Exception {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        socket.send(new DatagramPacket(bytes, bytes.length, address, port));
    }
}
