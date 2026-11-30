package vn.edu.ptit.npoj.application.question;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

class QuestionBankReaderTest {

    @TempDir
    Path tempDirectory;

    @Test
    void readsSyntheticQuestionAndCreatesStableChecksum() throws Exception {
        Path bank = tempDirectory.resolve("bank.json");
        Files.writeString(bank, """
                {"content":[{
                  "id":"00000000-0000-0000-0000-000000000001",
                  "code":1,
                  "alias":"SYNTHETIC-1",
                  "title":"Synthetic question",
                  "description":"<p>Test-only statement</p>",
                  "protocolType":"TCP_DATA",
                  "level":"EASY",
                  "status":"APPROVED",
                  "isPublic":true
                }]}
                """);
        var reader = new QuestionBankReader(JsonMapper.builder().build());

        var first = reader.read(bank).getFirst();
        var second = reader.read(bank).getFirst();

        assertThat(first.protocolType()).isEqualTo(ProtocolType.TCP_DATA);
        assertThat(first.checksum()).hasSize(64).isEqualTo(second.checksum());
        assertThat(first.manifestJson()).contains("SYNTHETIC-1");
    }
}
