package vn.edu.ptit.npoj.transport.support;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.Socket;
import java.util.IntSummaryStatistics;

public final class TcpDataReferenceClient {

    public String solve(String host, int port, String studentCode, String qCode) throws Exception {
        try (var socket = new Socket(host, port)) {
            socket.setSoTimeout(2_000);
            var input = new DataInputStream(socket.getInputStream());
            var output = new DataOutputStream(socket.getOutputStream());
            output.writeUTF(studentCode + ";" + qCode);
            output.flush();

            int length = input.readInt();
            var statistics = new IntSummaryStatistics();
            for (int index = 0; index < length; index++) {
                statistics.accept(input.readInt());
            }
            String answer = "%d;%d;%d".formatted(
                    statistics.getMin(), statistics.getMax(), statistics.getSum()
            );
            output.writeUTF(answer);
            output.flush();
            return answer;
        }
    }
}
