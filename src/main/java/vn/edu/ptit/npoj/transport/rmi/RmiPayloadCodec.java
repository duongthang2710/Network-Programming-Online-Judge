package vn.edu.ptit.npoj.transport.rmi;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.Collection;
import java.util.stream.Collectors;

final class RmiPayloadCodec {
    static final String INTEGER = "INT:";
    static final String INTEGER_ARRAY = "INT_ARRAY:";
    static final String DOUBLE_ARRAY = "DOUBLE_ARRAY:";
    static final String STRING = "STRING:";

    private RmiPayloadCodec() { }

    static Object decode(String payload) {
        if (payload.startsWith(INTEGER)) return Integer.valueOf(payload.substring(INTEGER.length()));
        if (payload.startsWith(INTEGER_ARRAY)) {
            return Arrays.stream(payload.substring(INTEGER_ARRAY.length()).split(","))
                    .mapToInt(Integer::parseInt).toArray();
        }
        if (payload.startsWith(DOUBLE_ARRAY)) {
            return Arrays.stream(payload.substring(DOUBLE_ARRAY.length()).split(","))
                    .mapToDouble(Double::parseDouble).toArray();
        }
        return payload.startsWith(STRING) ? payload.substring(STRING.length()) : payload;
    }

    static String encode(Object data) {
        if (data == null) throw new IllegalArgumentException("RMI submission data is required");
        if (data instanceof String string) return string;
        if (data instanceof Number || data instanceof Boolean || data instanceof Character) return data.toString();
        if (data instanceof Collection<?> collection) {
            return collection.stream().map(RmiPayloadCodec::scalar)
                    .collect(Collectors.joining(",", "[", "]"));
        }
        if (data.getClass().isArray()) {
            int length = Array.getLength(data);
            return java.util.stream.IntStream.range(0, length)
                    .mapToObj(index -> scalar(Array.get(data, index)))
                    .collect(Collectors.joining(",", "[", "]"));
        }
        throw new IllegalArgumentException("Unsupported RMI data submission type: " + data.getClass().getName());
    }

    private static String scalar(Object value) {
        if (value instanceof String || value instanceof Number || value instanceof Boolean || value instanceof Character) {
            return value.toString();
        }
        throw new IllegalArgumentException("RMI collection contains unsupported value");
    }
}
