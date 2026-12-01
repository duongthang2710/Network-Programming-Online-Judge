package vn.edu.ptit.npoj.application.judge.algorithm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

class CryptoAlgorithmsTest {
    @Test
    void matchesPublishedChecksumVectors() {
        assertThat(CryptoAlgorithms.sha256Hex("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(CryptoAlgorithms.hmacSha256Hex("key", "The quick brown fox jumps over the lazy dog"))
                .isEqualTo("f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8");
        assertThat(CryptoAlgorithms.crc32Hex("123456789".getBytes(StandardCharsets.UTF_8)))
                .isEqualTo("cbf43926");
    }

    @Test
    void computesStableMerkleRootsAndVerifiesRollingHashMatches() {
        assertThat(CryptoAlgorithms.merkleRootHex(List.of("a", "b", "c")))
                .hasSize(64)
                .isEqualTo(CryptoAlgorithms.merkleRootHex(List.of("a", "b", "c")));
        assertThat(CryptoAlgorithms.merkleRootHex(List.of("a", "b", "c")))
                .isNotEqualTo(CryptoAlgorithms.merkleRootHex(List.of("a", "c", "b")));
        assertThat(CryptoAlgorithms.hasRepeatedSubstring("abcab", 2)).isTrue();
        assertThat(CryptoAlgorithms.hasRepeatedSubstring("abcdef", 2)).isFalse();
        assertThatThrownBy(() -> CryptoAlgorithms.merkleRootHex(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
