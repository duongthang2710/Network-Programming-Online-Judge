package vn.edu.ptit.npoj.transport.common;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.util.Set;

public final class SafeObjectStreams {

    private SafeObjectStreams() {
    }

    public static ObjectInputStream input(InputStream source, int maxBytes, Class<?>... allowed)
            throws IOException {
        var names = java.util.Arrays.stream(allowed).map(Class::getName)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        var input = new ObjectInputStream(source);
        input.setObjectInputFilter(info -> decide(info, maxBytes, names));
        return input;
    }

    private static ObjectInputFilter.Status decide(
            ObjectInputFilter.FilterInfo info, int maxBytes, Set<String> allowed
    ) {
        if (info.depth() > 8 || info.references() > 32 || info.streamBytes() > maxBytes
                || info.arrayLength() > maxBytes) {
            return ObjectInputFilter.Status.REJECTED;
        }
        Class<?> type = info.serialClass();
        if (type == null) return ObjectInputFilter.Status.UNDECIDED;
        if (type.isPrimitive() || allowed.contains(type.getName())) {
            return ObjectInputFilter.Status.ALLOWED;
        }
        return ObjectInputFilter.Status.REJECTED;
    }
}
