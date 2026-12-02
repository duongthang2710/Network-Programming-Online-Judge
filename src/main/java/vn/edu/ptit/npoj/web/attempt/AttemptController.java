package vn.edu.ptit.npoj.web.attempt;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.application.attempt.AttemptService;
import vn.edu.ptit.npoj.security.JudgePrincipal;

@RestController
@RequestMapping("/api/v1/attempts")
@Validated
public class AttemptController {

    private final AttemptService service;

    public AttemptController(AttemptService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<StartAttemptResponse> start(
            @AuthenticationPrincipal JudgePrincipal principal,
            @Valid @RequestBody StartAttemptRequest request
    ) {
        var result = service.start(principal.userId(), request.questionAlias());
        return ResponseEntity.status(HttpStatus.CREATED).body(StartAttemptResponse.from(result));
    }

    @GetMapping
    AttemptHistoryResponse history(
            @AuthenticationPrincipal JudgePrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return AttemptHistoryResponse.from(service.history(principal.userId(), page, size));
    }

    @GetMapping("/{attemptId}")
    AttemptResponse get(
            @AuthenticationPrincipal JudgePrincipal principal,
            @PathVariable UUID attemptId
    ) {
        return AttemptResponse.from(service.get(principal.userId(), attemptId));
    }

    @GetMapping("/questions/{questionAlias}")
    java.util.List<vn.edu.ptit.npoj.domain.attempt.QuestionAttemptCommunication> communications(
            @AuthenticationPrincipal JudgePrincipal principal,
            @PathVariable String questionAlias,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit
    ) {
        return service.practiceCommunications(principal.userId(), questionAlias, limit);
    }
}
