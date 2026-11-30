package vn.edu.ptit.npoj.transport.common;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

import TCP.Product;
import UDP.Employee;

public final class ObjectPayloads {

    private ObjectPayloads() {
    }

    public static Product product(String payload) {
        String[] fields = fields(payload);
        return new Product(Integer.parseInt(fields[0]), decode(fields[1]),
                Double.parseDouble(fields[2]), Integer.parseInt(fields[3]));
    }

    public static String canonical(Product product) {
        return product.getId() + "|" + encode(product.getName()) + "|"
                + decimal(product.getPrice()) + "|" + product.getDiscount();
    }

    public static Employee employee(String payload) {
        String[] fields = fields(payload);
        return new Employee(fields[0], decode(fields[1]), Double.parseDouble(fields[2]), fields[3]);
    }

    public static String canonical(Employee employee) {
        return employee.getId() + "|" + encode(employee.getName()) + "|"
                + decimal(employee.getSalary()) + "|" + employee.getHireDate();
    }

    private static String[] fields(String value) {
        String[] fields = value.split("\\|", -1);
        if (fields.length != 4) throw new IllegalArgumentException("Object payload has invalid shape");
        return fields;
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
