package vn.edu.ptit.npoj.transport.common;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

import TCP.Product;
import TCP.Student;
import TCP.Address;
import TCP.Customer;
import TCP.Laptop;
import UDP.Book;
import UDP.Employee;
import UDP.PricedProduct;

public final class ObjectPayloads {
    public static final String STUDENT = "STUDENT:";
    public static final String PRICED_PRODUCT = "PRICED_PRODUCT:";
    public static final String LAPTOP = "LAPTOP:";
    public static final String CUSTOMER = "CUSTOMER:";
    public static final String ADDRESS = "ADDRESS:";
    public static final String UDP_PRODUCT = "UDP_PRODUCT:";
    public static final String BOOK = "BOOK:";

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

    public static java.io.Serializable tcpObject(String payload) {
        if (payload.startsWith(LAPTOP)) {
            String[] fields = fields(payload.substring(LAPTOP.length()));
            return new Laptop(Integer.parseInt(fields[0]), decode(fields[1]), decode(fields[2]),
                    Integer.parseInt(fields[3]));
        }
        if (payload.startsWith(CUSTOMER)) {
            String[] fields = fields(payload.substring(CUSTOMER.length()), 5);
            return new Customer(Integer.parseInt(fields[0]), decode(fields[1]), decode(fields[2]),
                    decode(fields[3]), decode(fields[4]));
        }
        if (payload.startsWith(ADDRESS)) {
            String[] fields = fields(payload.substring(ADDRESS.length()), 5);
            return new Address(Integer.parseInt(fields[0]), decode(fields[1]), decode(fields[2]),
                    decode(fields[3]), decode(fields[4]));
        }
        if (!payload.startsWith(STUDENT)) return product(payload);
        String[] fields = fields(payload.substring(STUDENT.length()));
        return new Student(Integer.parseInt(fields[0]), decode(fields[1]),
                Float.parseFloat(fields[2]), fields[3]);
    }

    public static String canonicalTcp(java.io.Serializable value) {
        if (value instanceof Product product) return canonical(product);
        if (value instanceof Student student) {
            return student.getId() + "|" + encode(student.getCode()) + "|"
                    + decimal(student.getGpa()) + "|" + student.getGpaLetter();
        }
        if (value instanceof Laptop laptop) return String.join("|", Integer.toString(laptop.getId()),
                encode(laptop.getCode()), encode(laptop.getName()), Integer.toString(laptop.getQuantity()));
        if (value instanceof Customer customer) return String.join("|", Integer.toString(customer.getId()),
                encode(customer.getCode()), encode(customer.getName()), encode(customer.getDayOfBirth()),
                encode(customer.getUserName()));
        if (value instanceof Address address) return String.join("|", Integer.toString(address.getId()),
                encode(address.getCode()), encode(address.getAddressLine()), encode(address.getCity()),
                encode(address.getPostalCode()));
        throw new IllegalArgumentException("Unsupported TCP object type");
    }

    public static Employee employee(String payload) {
        String[] fields = fields(payload);
        return new Employee(fields[0], decode(fields[1]), Double.parseDouble(fields[2]), fields[3]);
    }

    public static String canonical(Employee employee) {
        return employee.getId() + "|" + encode(employee.getName()) + "|"
                + decimal(employee.getSalary()) + "|" + employee.getHireDate();
    }

    public static java.io.Serializable udpObject(String payload) {
        if (payload.startsWith(UDP_PRODUCT)) {
            String[] fields = fields(payload.substring(UDP_PRODUCT.length()));
            return new UDP.Product(fields[0], decode(fields[1]), decode(fields[2]), Integer.parseInt(fields[3]));
        }
        if (payload.startsWith(BOOK)) {
            String[] fields = fields(payload.substring(BOOK.length()), 5);
            return new Book(fields[0], decode(fields[1]), decode(fields[2]), decode(fields[3]), decode(fields[4]));
        }
        if (!payload.startsWith(PRICED_PRODUCT)) return employee(payload);
        String[] fields = payload.substring(PRICED_PRODUCT.length()).split("\\|", -1);
        if (fields.length != 6) throw new IllegalArgumentException("Object payload has invalid shape");
        var product = new PricedProduct(fields[0], decode(fields[1]),
                Double.parseDouble(fields[2]), Double.parseDouble(fields[3]),
                Double.parseDouble(fields[4]));
        product.setFinalPrice(Double.parseDouble(fields[5]));
        return product;
    }

    public static String canonicalUdp(java.io.Serializable value) {
        if (value instanceof Employee employee) return canonical(employee);
        if (value instanceof PricedProduct product) {
            return String.join("|", product.getId(), encode(product.getName()),
                    decimal(product.getBasePrice()), decimal(product.getTaxRate()),
                    decimal(product.getDiscountRate()), decimal(product.getFinalPrice()));
        }
        if (value instanceof UDP.Product product) return String.join("|", product.getId(),
                encode(product.getCode()), encode(product.getName()), Integer.toString(product.getQuantity()));
        if (value instanceof Book book) return String.join("|", book.getId(), encode(book.getTitle()),
                encode(book.getAuthor()), encode(book.getIsbn()), encode(book.getPublishDate()));
        throw new IllegalArgumentException("Unsupported UDP object type");
    }

    private static String[] fields(String value) {
        return fields(value, 4);
    }

    private static String[] fields(String value, int count) {
        String[] fields = value.split("\\|", -1);
        if (fields.length != count) throw new IllegalArgumentException("Object payload has invalid shape");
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
