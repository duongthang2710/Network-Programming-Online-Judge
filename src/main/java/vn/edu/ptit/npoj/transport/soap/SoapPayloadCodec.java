package vn.edu.ptit.npoj.transport.soap;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import SOAP.Customer;
import SOAP.ProductY;

final class SoapPayloadCodec {
    private static final String STRING = "STRING:";
    private static final String STRING_ARRAY = "STRING_ARRAY:";
    private static final String CHARACTER_ARRAY = "CHAR_ARRAY:";
    private static final String PRODUCT = "PRODUCT_Y:";
    private static final String CUSTOMERS = "CUSTOMERS:";
    private static final String ITEM_SEPARATOR = "\u001e";

    private SoapPayloadCodec() { }

    static String string(String payload) {
        return payload.startsWith(STRING) ? payload.substring(STRING.length()) : payload;
    }

    static List<String> stringArray(String payload) {
        String value = requirePrefix(payload, STRING_ARRAY);
        return value.isEmpty() ? List.of() : List.of(value.split(ITEM_SEPARATOR, -1));
    }

    static List<Integer> characterArray(String payload) {
        String value = requirePrefix(payload, CHARACTER_ARRAY);
        return value.isBlank() ? List.of() : Arrays.stream(value.split(","))
                .map(String::trim).map(Integer::valueOf).toList();
    }

    static ProductY product(String payload) {
        String[] fields = fields(requirePrefix(payload, PRODUCT), 5);
        var value = new ProductY();
        value.setName(fields[0]);
        value.setPrice(Double.parseDouble(fields[1]));
        value.setTaxRate(Double.parseDouble(fields[2]));
        value.setDiscount(Double.parseDouble(fields[3]));
        value.setFinalPrice(Double.parseDouble(fields[4]));
        return value;
    }

    static List<Customer> customers(String payload) {
        String value = requirePrefix(payload, CUSTOMERS);
        if (value.isEmpty()) return List.of();
        return Arrays.stream(value.split(ITEM_SEPARATOR, -1)).map(row -> {
            String[] fields = fields(row, 3);
            var customer = new Customer();
            customer.setCustomerId(fields[0]);
            customer.setPurchaseCount(Integer.parseInt(fields[1]));
            customer.setTotalSpent(Double.parseDouble(fields[2]));
            return customer;
        }).toList();
    }

    static String encodeStrings(List<String> values) {
        requireCollection(values);
        return values.stream().map(value -> {
                    if (value == null || value.indexOf('\u001e') >= 0) {
                        throw new IllegalArgumentException("SOAP string array contains an invalid value");
                    }
                    return value;
                })
                .collect(Collectors.joining(ITEM_SEPARATOR));
    }

    static String encodeIntegers(List<Integer> values) {
        requireCollection(values);
        return values.stream().map(value -> {
            if (value == null) throw new IllegalArgumentException("SOAP array contains null");
            return value.toString();
        }).collect(Collectors.joining(",", "[", "]"));
    }

    static String encode(ProductY value) {
        if (value == null) throw new IllegalArgumentException("SOAP ProductY is required");
        return String.join("|", requireScalar(value.getName()), decimal(value.getPrice()),
                decimal(value.getTaxRate()), decimal(value.getDiscount()), decimal(value.getFinalPrice()));
    }

    static String encodeCustomers(List<Customer> values) {
        requireCollection(values);
        if (values.isEmpty()) return "[]";
        return values.stream().map(value -> {
            if (value == null) throw new IllegalArgumentException("SOAP customer list contains null");
            return String.join("|", requireScalar(value.getCustomerId()),
                    Integer.toString(value.getPurchaseCount()), decimal(value.getTotalSpent()));
        }).collect(Collectors.joining(ITEM_SEPARATOR));
    }

    private static String requirePrefix(String payload, String prefix) {
        if (payload == null || !payload.startsWith(prefix)) {
            throw new IllegalArgumentException("Unexpected SOAP challenge profile");
        }
        return payload.substring(prefix.length());
    }

    private static String[] fields(String value, int count) {
        String[] fields = value.split("\\|", -1);
        if (fields.length != count) throw new IllegalArgumentException("Invalid SOAP object payload");
        return fields;
    }

    private static void requireCollection(List<?> values) {
        if (values == null) throw new IllegalArgumentException("SOAP submission data is required");
    }

    private static String requireScalar(String value) {
        if (value == null) throw new IllegalArgumentException("SOAP value is required");
        if (value.indexOf('\u001e') >= 0 || value.indexOf('|') >= 0) {
            throw new IllegalArgumentException("SOAP value contains a reserved separator");
        }
        return value;
    }

    private static String decimal(double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("SOAP decimal must be finite");
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
