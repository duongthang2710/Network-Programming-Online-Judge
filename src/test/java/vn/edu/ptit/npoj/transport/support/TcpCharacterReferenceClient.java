package vn.edu.ptit.npoj.transport.support;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class TcpCharacterReferenceClient {

    public String solve(String host, int port, String studentCode, String qCode) throws Exception {
        try (var socket = new Socket(host, port)) {
            socket.setSoTimeout(2_000);
            var reader = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.UTF_8
            ));
            var writer = new BufferedWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8
            ));
            writer.write(studentCode + ";" + qCode);
            writer.newLine();
            writer.flush();

            String payload = reader.readLine();
            String normalized = payload.toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9 ]", " ")
                    .trim()
                    .replaceAll(" +", " ");
            Map<String, Integer> counts = new TreeMap<>();
            for (String word : normalized.split(" ")) {
                counts.merge(word, 1, Integer::sum);
            }
            String answer = counts.entrySet().stream()
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .collect(Collectors.joining("|"));
            writer.write(answer);
            writer.newLine();
            writer.flush();
            return answer;
        }
    }
}
