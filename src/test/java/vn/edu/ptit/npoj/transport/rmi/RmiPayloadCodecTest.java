package vn.edu.ptit.npoj.transport.rmi;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class RmiPayloadCodecTest {
    @Test
    void encodesNestedCollectionsAndArraysUsedByLegacyCombinationQuestions() {
        assertThat(RmiPayloadCodec.encode(List.of(List.of(1, 2), List.of(3, 4))))
                .isEqualTo("[[1,2],[3,4]]");
        assertThat(RmiPayloadCodec.encode(new int[][]{{3, 4, 5}, {6, 8, 10}}))
                .isEqualTo("[[3,4,5],[6,8,10]]");
    }
}
