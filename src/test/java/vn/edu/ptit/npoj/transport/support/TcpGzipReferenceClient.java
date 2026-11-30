package vn.edu.ptit.npoj.transport.support;

import java.io.ByteArrayOutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class TcpGzipReferenceClient {
    public String solve(String host, int port, String studentCode, String qCode) throws Exception {
        try (var socket = new Socket(host, port);
             var gzipOutput = new GZIPOutputStream(socket.getOutputStream(), true)) {
            writeLine(gzipOutput, studentCode + ";" + qCode);
            var gzipInput = new GZIPInputStream(socket.getInputStream());
            String answer = Integer.toString(Arrays.stream(readLine(gzipInput).split(","))
                    .mapToInt(Integer::parseInt).sum());
            writeLine(gzipOutput, answer);
            gzipOutput.finish();
            return answer;
        }
    }

    private static void writeLine(GZIPOutputStream output, String value) throws Exception {
        output.write((value + "\n").getBytes(StandardCharsets.UTF_8));
        output.flush();
    }

    private static String readLine(GZIPInputStream input) throws Exception {
        var bytes = new ByteArrayOutputStream();
        for (int value; (value = input.read()) != -1;) {
            if (value == '\n') return bytes.toString(StandardCharsets.UTF_8);
            bytes.write(value);
        }
        throw new java.io.EOFException();
    }
}
