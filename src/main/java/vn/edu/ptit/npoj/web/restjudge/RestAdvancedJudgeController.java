package vn.edu.ptit.npoj.web.restjudge;

import java.util.Arrays;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
        String status = RestJudgeFacade.required(request.answer(), "status").asText();
        return result(judge.submitCorrelated(request.studentCode(), request.qCode(), requestId,
                status, ProtocolType.REST_METHOD));
    }

    @GetMapping("/header")
    ResponseEntity<RestChallengeResponse> header(@RequestParam String studentCode,
                                                  @RequestParam String qCode) {
        var challenge = judge.begin(studentCode, qCode, ProtocolType.REST_HEADER);
        String[] fields = challenge.payload().split(Q2051Handler.SEPARATOR, 2);
        var data = jsonMapper.createArrayNode();
        Arrays.stream(fields[1].split(",")).mapToInt(Integer::parseInt).forEach(data::add);
        return ResponseEntity.ok().header("X-Checksum", fields[0])
                .body(new RestChallengeResponse(challenge.requestId(), data));
    }

    @PostMapping("/header/submit")
    RestSubmitResponse submitHeader(@Valid @RequestBody RestCorrelationRequest request,
                                    @RequestHeader("X-Checksum") String checksum) {
        return result(judge.submitCorrelated(request.studentCode(), request.qCode(),
                request.requestId(), checksum, ProtocolType.REST_HEADER));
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
                                  @RequestParam String currency) {
        return result(judge.submitCorrelated(studentCode, qCode, requestId,
                productId + "|" + currency, ProtocolType.REST_PATH));
    }

    private static RestSubmitResponse result(Verdict verdict) {
        return new RestSubmitResponse(verdict == Verdict.ACCEPTED ? "AC" : "WA");
    }
}
