package vn.edu.ptit.npoj.web.restjudge;

import java.util.Arrays;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import org.springframework.stereotype.Service;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;
import vn.edu.ptit.npoj.web.error.ApiException;
import org.springframework.http.HttpStatus;

@Service
public class RestJudgeFacade {
    private final NetworkJudge judge;
    private final JsonMapper objectMapper;

    public RestJudgeFacade(NetworkJudge judge, JsonMapper objectMapper) {
        this.judge = judge;
        this.objectMapper = objectMapper;
    }

    public RestChallengeResponse start(String studentCode, String qCode, ProtocolType protocol) {
        var challenge = judge.begin(studentCode, qCode, protocol);
        return new RestChallengeResponse(challenge.requestId(), decode(challenge.payload(), protocol));
    }

    public RestSubmitResponse submit(RestSubmitRequest request, ProtocolType protocol) {
        Verdict verdict = judge.submitCorrelated(
                request.studentCode(), request.qCode(), request.requestId(),
                canonicalAnswer(request.answer(), protocol), protocol
        );
        return new RestSubmitResponse(verdict == Verdict.ACCEPTED ? "AC" : "WA");
    }

    private JsonNode decode(String payload, ProtocolType protocol) {
        return switch (protocol) {
            case REST_DATA -> {
                ArrayNode array = objectMapper.createArrayNode();
                Arrays.stream(payload.split(",")).mapToInt(Integer::parseInt).forEach(array::add);
                yield array;
            }
            case REST_CHARACTER -> objectMapper.getNodeFactory().textNode(payload);
            case REST_OBJECT -> objectMapper.readTree(payload);
            default -> throw new IllegalArgumentException("Unsupported basic REST protocol");
        };
    }

    private String canonicalAnswer(JsonNode answer, ProtocolType protocol) {
        return switch (protocol) {
            case REST_DATA, REST_CHARACTER -> answer.asText();
            case REST_OBJECT -> required(answer, "finalPrice").asText();
            default -> throw new IllegalArgumentException("Unsupported basic REST protocol");
        };
    }

    static JsonNode required(JsonNode object, String field) {
        JsonNode value = object == null ? null : object.get(field);
        if (value == null || value.isNull()) throw new ApiException(
                HttpStatus.BAD_REQUEST, "INVALID_REST_ANSWER", "Missing answer." + field);
        return value;
    }
}
