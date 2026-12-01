package vn.edu.ptit.npoj.application.judge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageManifest;

@Component
public class QuestionCoverageManifestWriter {
    private final JsonMapper jsonMapper;

    public QuestionCoverageManifestWriter(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public void write(Path target, QuestionCoverageManifest manifest) {
        if (target == null) throw new IllegalArgumentException("Coverage target path is required");
        Path absolute = target.toAbsolutePath().normalize();
        Path parent = absolute.getParent();
        if (parent == null) throw new IllegalArgumentException("Coverage target must have a parent directory");
        try {
            Files.createDirectories(parent);
            Path temporary = Files.createTempFile(parent, ".coverage-", ".json.tmp");
            try {
                String json = jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(manifest);
                Files.writeString(temporary, json + System.lineSeparator(), StandardCharsets.UTF_8);
                move(temporary, absolute);
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot write private coverage manifest to " + absolute, exception);
        }
    }

    private static void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
