package vn.edu.ptit.npoj.application.judge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

class QuestionCoverageManifestReaderTest {
    @TempDir
    Path tempDirectory;

    @Test
    void readsPrivateCoverageMetadataWithoutQuestionContent() throws Exception {
        Path path = tempDirectory.resolve("coverage.json");
        Files.writeString(path, manifest("Q1511", "SUPPORTED", "tcp-byte-checksum", null));

        var result = new QuestionCoverageManifestReader(JsonMapper.builder().build()).read(path);

        assertThat(result.schemaVersion()).isEqualTo(1);
        assertThat(result.questions()).singleElement().satisfies(entry -> {
            assertThat(entry.alias()).isEqualTo("Q1511");
            assertThat(entry.status()).isEqualTo(QuestionSupportStatus.SUPPORTED);
            assertThat(entry.implementationKey()).isEqualTo("tcp-byte-checksum");
        });
    }

    @Test
    void rejectsDuplicateAliases() throws Exception {
        Path path = tempDirectory.resolve("duplicate.json");
        String entry = question("Q1511", "SUPPORTED", "handler", null);
        Files.writeString(path, "{\"schemaVersion\":1,\"questions\":[" + entry + "," + entry + "]}");

        assertThatThrownBy(() -> new QuestionCoverageManifestReader(JsonMapper.builder().build()).read(path))
                .isInstanceOf(IllegalStateException.class)
                .hasRootCauseMessage("Duplicate coverage alias: Q1511");
    }

    private static String manifest(String alias, String status, String implementation, String decision) {
        return "{\"schemaVersion\":1,\"questions\":[" + question(alias, status, implementation, decision) + "]}";
    }

    private static String question(String alias, String status, String implementation, String decision) {
        return "{\"alias\":\"" + alias + "\",\"protocolType\":\"TCP_BYTE_RAW\","
                + "\"implementationKey\":\"" + implementation + "\",\"status\":\"" + status + "\","
                + "\"sourceChecksum\":\"" + "a".repeat(64) + "\",\"decisionId\":"
                + (decision == null ? "null" : "\"" + decision + "\"")
                + ",\"parameters\":{\"length\":12}}";
    }
}
