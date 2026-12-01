package vn.edu.ptit.npoj.application.judge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageEntry;
import vn.edu.ptit.npoj.domain.judge.QuestionCoverageManifest;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.domain.question.QuestionSupportStatus;

@Component
public class QuestionCoverageManifestReader {
    private final JsonMapper jsonMapper;

    public QuestionCoverageManifestReader(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public QuestionCoverageManifest read(Path path) {
        try {
            JsonNode root = jsonMapper.readTree(Files.readString(path, StandardCharsets.UTF_8));
            int schemaVersion = requiredInt(root, "schemaVersion");
            JsonNode questions = root.get("questions");
            if (questions == null || !questions.isArray()) {
                throw new IllegalArgumentException("Coverage manifest must contain a questions array");
            }
            List<QuestionCoverageEntry> entries = new ArrayList<>();
            var aliases = new HashSet<String>();
            for (JsonNode node : questions) {
                String alias = requiredText(node, "alias");
                if (!aliases.add(alias)) throw new IllegalArgumentException("Duplicate coverage alias: " + alias);
                entries.add(new QuestionCoverageEntry(
                        alias,
                        enumValue(node, "protocolType", ProtocolType.class),
                        optionalText(node, "implementationKey"),
                        enumValue(node, "status", QuestionSupportStatus.class),
                        requiredText(node, "sourceChecksum"),
                        optionalText(node, "decisionId"),
                        parameters(node.get("parameters"))
                ));
            }
            return new QuestionCoverageManifest(schemaVersion, entries);
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Cannot read question coverage manifest from " + path, exception);
        }
    }

    private static int requiredInt(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber()) {
            throw new IllegalArgumentException("Missing integer field: " + field);
        }
        return value.asInt();
    }

    private static String requiredText(JsonNode node, String field) {
        String value = optionalText(node, field);
        if (value == null) throw new IllegalArgumentException("Missing text field: " + field);
        return value;
    }

    private static String optionalText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Invalid text field: " + field);
        }
        return value.asText();
    }

    private static <E extends Enum<E>> E enumValue(JsonNode node, String field, Class<E> type) {
        try {
            return Enum.valueOf(type, requiredText(node, field));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid enum field: " + field, exception);
        }
    }

    private static Map<String, String> parameters(JsonNode node) {
        if (node == null || node.isNull()) return Map.of();
        if (!node.isObject()) throw new IllegalArgumentException("Coverage parameters must be an object");
        Map<String, String> parameters = new LinkedHashMap<>();
        node.properties().forEach(entry -> {
            JsonNode value = entry.getValue();
            if (!value.isValueNode() || value.isNull()) {
                throw new IllegalArgumentException("Coverage parameter must be a scalar: " + entry.getKey());
            }
            parameters.put(entry.getKey(), value.asText());
        });
        return Map.copyOf(parameters);
    }
}
