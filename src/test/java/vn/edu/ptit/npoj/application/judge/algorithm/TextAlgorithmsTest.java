package vn.edu.ptit.npoj.application.judge.algorithm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class TextAlgorithmsTest {
    @Test
    void normalizesAndMasksSensitiveLogData() {
        assertThat(TextAlgorithms.slug("  Đường truyền MẠNG -- số 1 ")).isEqualTo("duong-truyen-mang-so-1");
        assertThat(TextAlgorithms.maskSensitive(
                "email=a.user@example.com phone=+84 912-345-678 token:secret api_key=abc"))
                .isEqualTo("email=[REDACTED] phone=[REDACTED] [REDACTED] [REDACTED]");
        assertThat(TextAlgorithms.maskNetworkLabSensitive(
                "email=a@example.com phone=0123456789 token=secret"))
                .isEqualTo("email=[EMAIL] phone=[PHONE] token=[TOKEN]");
    }

    @Test
    void kmpFindsOverlappingOccurrencesAndRejectsEmptyPattern() {
        assertThat(TextAlgorithms.kmpOccurrences("aaaa", "aa")).containsExactly(0, 1, 2);
        assertThat(TextAlgorithms.kmpOccurrences("network judge", "judge")).containsExactly(8);
        assertThatThrownBy(() -> TextAlgorithms.kmpOccurrences("text", ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void computesEditDistanceAnagramsAndBigramsDeterministically() {
        assertThat(TextAlgorithms.editDistance("kitten", "sitting")).isEqualTo(3);
        assertThat(TextAlgorithms.groupAnagrams(List.of("Tea", "eat", "bat", "ate")))
                .containsExactly(List.of("bat"), List.of("ate", "eat", "Tea"));
        assertThat(TextAlgorithms.bigramCounts("Error timeout error timeout resolved"))
                .containsEntry("error timeout", 2)
                .containsEntry("timeout error", 1)
                .containsEntry("timeout resolved", 1);
    }
}
