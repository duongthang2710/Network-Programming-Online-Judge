package vn.edu.ptit.npoj.domain.judge;

import java.nio.charset.StandardCharsets;

public final class SeedMixer {
    private SeedMixer() {
    }

    public static long mix(long seed, String namespace) {
        if (namespace == null || namespace.isBlank()) {
            throw new IllegalArgumentException("Seed namespace is required");
        }
        long hash = 0xcbf29ce484222325L;
        for (byte value : namespace.getBytes(StandardCharsets.UTF_8)) {
            hash ^= value & 0xffL;
            hash *= 0x100000001b3L;
        }
        long mixed = seed ^ hash;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58476d1ce4e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d049bb133111ebL;
        return mixed ^ (mixed >>> 31);
    }
}
