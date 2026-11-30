package vn.edu.ptit.npoj.transport.common;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InvalidClassException;
import java.io.ObjectOutputStream;
import java.util.ArrayList;

import TCP.Product;
import org.junit.jupiter.api.Test;

class SafeObjectStreamsTest {
    @Test
    void rejectsSerializableClassesOutsideAllowList() throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var output = new ObjectOutputStream(bytes)) {
            output.writeObject(new ArrayList<>(java.util.List.of("unexpected")));
        }
        try (var input = SafeObjectStreams.input(
                new ByteArrayInputStream(bytes.toByteArray()), 4096, String.class, Product.class
        )) {
            assertThatThrownBy(input::readObject).isInstanceOf(InvalidClassException.class);
        }
    }
}
