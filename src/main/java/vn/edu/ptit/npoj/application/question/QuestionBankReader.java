package vn.edu.ptit.npoj.application.question;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSource;

@Component
public class QuestionBankReader {

    private final JsonMapper jsonMapper;

    public QuestionBankReader(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public List<QuestionSource> read(Path path) {
        try {
            JsonNode root = jsonMapper.readTree(Files.readString(path, StandardCharsets.UTF_8));
            JsonNode content = root.get("content");
            if (content == null || !content.isArray()) {
                throw new IllegalArgumentException("Question bank must contain a content array");
            }

            List<QuestionSource> questions = new ArrayList<>();
            for (JsonNode node : content) {
                String manifest = jsonMapper.writeValueAsString(node);
                questions.add(new QuestionSource(
                        UUID.fromString(requiredText(node, "id")),
                        requiredInt(node, "code"),
                        requiredText(node, "alias"),
                        requiredText(node, "title"),
                        requiredText(node, "description"),
                        ProtocolType.valueOf(requiredText(node, "protocolType")),
                        requiredText(node, "level"),
                        requiredText(node, "status"),
                        node.path("isPublic").asBoolean(false),
                        manifest,
                        sha256(manifest)
                ));
            }
            return List.copyOf(questions);
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Cannot read question bank from " + path, exception);
        }
    }

    private String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Missing text field: " + field);
        }
        return value.asText();
    }

    private int requiredInt(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber()) {
            throw new IllegalArgumentException("Missing integer field: " + field);
        }
        return value.asInt();
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
