package vn.edu.ptit.npoj.transport.support;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.Socket;

import TCP.Product;

public class TcpObjectReferenceClient {
    public Product solve(String host, int port, String studentCode, String qCode) throws Exception {
        try (var socket = new Socket(host, port)) {
            var output = new ObjectOutputStream(socket.getOutputStream());
            output.flush();
            var input = new ObjectInputStream(socket.getInputStream());
            output.writeObject(studentCode + ";" + qCode);
            output.flush();
            var product = (Product) input.readObject();
            product.setPrice(BigDecimal.valueOf(product.getPrice() * (100 - product.getDiscount()) / 100.0)
                    .setScale(2, RoundingMode.HALF_UP).doubleValue());
            output.writeObject(product);
            output.flush();
            return product;
        }
    }
}
