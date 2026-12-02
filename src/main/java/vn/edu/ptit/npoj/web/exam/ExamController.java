package vn.edu.ptit.npoj.web.exam;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.application.exam.ExamService;
import vn.edu.ptit.npoj.application.attempt.ExamServerResolver;
import vn.edu.ptit.npoj.domain.exam.ExamSession;
import vn.edu.ptit.npoj.domain.exam.ExamTemplate;
import vn.edu.ptit.npoj.security.JudgePrincipal;
import vn.edu.ptit.npoj.web.attempt.StartAttemptResponse;

@Validated
@RestController
@RequestMapping("/api/v1/exams")
public class ExamController {
    private final ExamService service;
    private final ExamServerResolver serverResolver;
    public ExamController(ExamService service, ExamServerResolver serverResolver) {
        this.service = service;
        this.serverResolver = serverResolver;
    }

    @GetMapping List<ExamTemplate> templates() { return service.templates(); }

    @PostMapping("/{templateId}/sessions")
    ExamSession start(@AuthenticationPrincipal JudgePrincipal principal, @PathVariable UUID templateId) {
        return service.start(principal.userId(), templateId);
    }

    @GetMapping("/sessions/{sessionId}")
    ExamSession session(@AuthenticationPrincipal JudgePrincipal principal, @PathVariable UUID sessionId) {
        return service.session(principal.userId(), sessionId);
    }

    @PostMapping("/sessions/{sessionId}/items/{position}/attempt")
    StartAttemptResponse startItem(@AuthenticationPrincipal JudgePrincipal principal,
            @PathVariable UUID sessionId, @PathVariable @Min(1) int position) {
        return StartAttemptResponse.from(service.startItem(principal.userId(), sessionId, position));
    }

    @PostMapping("/sessions/{sessionId}/items/{position}/access")
    ExamItemAccessResponse accessItem(@AuthenticationPrincipal JudgePrincipal principal,
            @PathVariable UUID sessionId, @PathVariable @Min(1) int position) {
        var result = service.accessItem(principal.userId(), sessionId, position);
        return ExamItemAccessResponse.from(result, serverResolver.resolve(result.target().protocolType()));
    }

    @PostMapping("/sessions/{sessionId}/finish")
    ExamSession finish(@AuthenticationPrincipal JudgePrincipal principal, @PathVariable UUID sessionId) {
        return service.finish(principal.userId(), sessionId);
    }
}
