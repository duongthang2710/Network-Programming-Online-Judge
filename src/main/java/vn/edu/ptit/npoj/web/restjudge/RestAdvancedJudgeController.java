package vn.edu.ptit.npoj.web.restjudge;

import java.util.Arrays;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.application.judge.Q2051Handler;
import vn.edu.ptit.npoj.application.network.NetworkJudge;
import vn.edu.ptit.npoj.domain.attempt.Verdict;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@RestController
@RequestMapping("/api/rest")
public class RestAdvancedJudgeController {
    private final NetworkJudge judge;
    private final JsonMapper jsonMapper;

    public RestAdvancedJudgeController(NetworkJudge judge, JsonMapper jsonMapper) {
        this.judge = judge;
        this.jsonMapper = jsonMapper;
    }

    @GetMapping("/method")
    RestChallengeResponse method(@RequestParam String studentCode, @RequestParam String qCode) {
        var challenge = judge.begin(studentCode, qCode, ProtocolType.REST_METHOD);
        return new RestChallengeResponse(challenge.requestId(), jsonMapper.readTree(challenge.payload()));
    }

    @PutMapping("/method/{requestId}")
    RestSubmitResponse submitMethod(@PathVariable String requestId,
                                    @Valid @RequestBody RestMethodSubmitRequest request) {
        String status;
        if (request.answer().isTextual() || request.answer().isNumber()) {
            status = request.answer().asText();
        } else {
            status = RestJudgeFacade.required(request.answer(), "status").asText();
            JsonNode activatedBy = request.answer().get("activatedBy");
            if (activatedBy != null) {
                status += activatedBy.asText().equals(request.studentCode().toUpperCase(java.util.Locale.ROOT))
                        ? "|SELF" : "|INVALID";
            }
        }
        return result(judge.submitCorrelated(request.studentCode(), request.qCode(), requestId,
                status, ProtocolType.REST_METHOD));
    }

    @PatchMapping("/method/{requestId}")
    RestSubmitResponse patchMethod(@PathVariable String requestId,
                                   @RequestHeader("If-Match") String ifMatch,
                                   @Valid @RequestBody RestMethodSubmitRequest request) {
        String status = RestJudgeFacade.required(request.answer(), "status").asText();
        return result(judge.submitCorrelated(request.studentCode(), request.qCode(), requestId,
                status + "|" + ifMatch, ProtocolType.REST_METHOD));
    }

    @GetMapping("/header")
    ResponseEntity<RestChallengeResponse> header(@RequestParam String studentCode,
                                                  @RequestParam String qCode) {
        var challenge = judge.begin(studentCode, qCode, ProtocolType.REST_HEADER);
        if (challenge.payload().startsWith("HEADER_REPLAY:")) {
            String[] fields = challenge.payload().substring("HEADER_REPLAY:".length())
                    .split(Q2051Handler.SEPARATOR, 2);
            return ResponseEntity.ok().header("X-Checksum", fields[0])
                    .body(new RestChallengeResponse(challenge.requestId(), jsonMapper.readTree(fields[1])));
        }
        if (challenge.payload().startsWith("HEADER_SIGNATURE:")) {
            return ResponseEntity.ok(new RestChallengeResponse(challenge.requestId(),
                    jsonMapper.readTree(challenge.payload().substring("HEADER_SIGNATURE:".length()))));
        }
        if (challenge.payload().startsWith("JSON:")) {
            return ResponseEntity.ok(new RestChallengeResponse(challenge.requestId(),
                    jsonMapper.readTree(challenge.payload().substring("JSON:".length()))));
        }
        String[] fields = challenge.payload().split(Q2051Handler.SEPARATOR, 2);
        var data = jsonMapper.createArrayNode();
        Arrays.stream(fields[1].split(",")).mapToInt(Integer::parseInt).forEach(data::add);
        return ResponseEntity.ok().header("X-Checksum", fields[0])
                .body(new RestChallengeResponse(challenge.requestId(), data));
    }

    @PostMapping("/header/submit")
    RestSubmitResponse submitHeader(@Valid @RequestBody RestCorrelationRequest request,
                                    @RequestHeader(value = "X-Checksum", required = false) String checksum,
                                    @RequestHeader(value = "X-Signature", required = false) String signature) {
        String answer = signature != null
                ? signature + "|" + request.studentCode().toUpperCase(java.util.Locale.ROOT)
                : checksum;
        if ((answer == null || answer.isBlank()) && request.answer() != null) {
            answer = request.answer().asText();
            if (answer.matches("[0-9a-f]{64}")) {
                answer += "|" + request.studentCode().toUpperCase(java.util.Locale.ROOT);
            }
        }
        if (answer == null || answer.isBlank()) {
            throw new vn.edu.ptit.npoj.web.error.ApiException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "MISSING_REST_HEADER", "X-Checksum or X-Signature is required");
        }
        return result(judge.submitCorrelated(request.studentCode(), request.qCode(),
                request.requestId(), answer, ProtocolType.REST_HEADER));
    }

    @GetMapping("/path")
    RestChallengeResponse path(@RequestParam String studentCode, @RequestParam String qCode) {
        var challenge = judge.begin(studentCode, qCode, ProtocolType.REST_PATH);
        return new RestChallengeResponse(challenge.requestId(), jsonMapper.readTree(challenge.payload()));
    }

    @GetMapping("/path/{productId}")
    RestSubmitResponse submitPath(@PathVariable String productId,
                                  @RequestParam String studentCode,
                                  @RequestParam String qCode,
                                  @RequestParam String requestId,
                                  @RequestParam(required = false) String currency,
                                  @RequestParam(required = false) String status,
                                  @RequestParam(required = false) Integer page) {
        String answer = status == null ? productId + "|" + currency
                : productId + "|" + status + "|" + page;
        return result(judge.submitCorrelated(studentCode, qCode, requestId,
                answer, ProtocolType.REST_PATH));
    }

    @PostMapping("/path/submit")
    RestSubmitResponse submitPath(@Valid @RequestBody RestSubmitRequest request) {
        String answer = request.answer().isValueNode()
                ? request.answer().asText() : request.answer().toString();
        return result(judge.submitCorrelated(request.studentCode(), request.qCode(), request.requestId(),
                answer, ProtocolType.REST_PATH));
    }

    private static RestSubmitResponse result(Verdict verdict) {
        return new RestSubmitResponse(verdict == Verdict.ACCEPTED ? "AC" : "WA");
    }
}
