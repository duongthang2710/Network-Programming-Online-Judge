package vn.edu.ptit.npoj.web.restjudge;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.domain.question.ProtocolType;

@Validated
@RestController
@RequestMapping("/api/rest")
public class RestBasicJudgeController {
    private final RestJudgeFacade facade;

    public RestBasicJudgeController(RestJudgeFacade facade) { this.facade = facade; }

    @GetMapping("/data")
    RestChallengeResponse data(
            @RequestParam @Pattern(regexp="[A-Za-z0-9]{6,32}") String studentCode,
            @RequestParam @Pattern(regexp="[A-Za-z0-9]{8}") String qCode) {
        return facade.start(studentCode, qCode, ProtocolType.REST_DATA);
    }

    @PostMapping("/data/submit")
    RestSubmitResponse submitData(@Valid @RequestBody RestSubmitRequest request) {
        return facade.submit(request, ProtocolType.REST_DATA);
    }

    @GetMapping("/character")
    RestChallengeResponse character(@RequestParam String studentCode, @RequestParam String qCode) {
        return facade.start(studentCode, qCode, ProtocolType.REST_CHARACTER);
    }

    @PostMapping("/character/submit")
    RestSubmitResponse submitCharacter(@Valid @RequestBody RestSubmitRequest request) {
        return facade.submit(request, ProtocolType.REST_CHARACTER);
    }

    @GetMapping("/object")
    RestChallengeResponse object(@RequestParam String studentCode, @RequestParam String qCode) {
        return facade.start(studentCode, qCode, ProtocolType.REST_OBJECT);
    }

    @PostMapping("/object/submit")
    RestSubmitResponse submitObject(@Valid @RequestBody RestSubmitRequest request) {
        return facade.submit(request, ProtocolType.REST_OBJECT);
    }
}
