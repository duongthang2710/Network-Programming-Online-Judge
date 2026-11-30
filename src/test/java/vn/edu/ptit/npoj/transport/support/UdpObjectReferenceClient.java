package vn.edu.ptit.npoj.transport.support;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import UDP.Employee;

public class UdpObjectReferenceClient {
    public String solve(String host, int port, String studentCode, String qCode) throws Exception {
        try (var socket = new DatagramSocket()) {
            socket.setSoTimeout(2_000);
            byte[] handshake = (";" + studentCode + ";" + qCode).getBytes(StandardCharsets.UTF_8);
            var address = InetAddress.getByName(host);
            socket.send(new DatagramPacket(handshake, handshake.length, address, port));
            byte[] response = new byte[4096];
            var packet = new DatagramPacket(response, response.length);
            socket.receive(packet);
            byte[] body = Arrays.copyOf(packet.getData(), packet.getLength());
            String requestId = new String(body, 0, 8, StandardCharsets.US_ASCII);
            Employee employee;
            try (var input = new ObjectInputStream(new ByteArrayInputStream(body, 8, body.length - 8))) {
                employee = (Employee) input.readObject();
            }
            employee.setName(java.util.Arrays.stream(employee.getName().trim().toLowerCase().split("\\s+"))
                    .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                    .collect(java.util.stream.Collectors.joining(" ")));
            employee.setSalary(BigDecimal.valueOf(employee.getSalary() * 1.08)
                    .setScale(2, RoundingMode.HALF_UP).doubleValue());
            var submission = new ByteArrayOutputStream();
            submission.write(requestId.getBytes(StandardCharsets.US_ASCII));
            try (var output = new ObjectOutputStream(submission)) { output.writeObject(employee); }
            byte[] submitted = submission.toByteArray();
            socket.send(new DatagramPacket(submitted, submitted.length, address, port));
            return requestId;
        }
    }
}
