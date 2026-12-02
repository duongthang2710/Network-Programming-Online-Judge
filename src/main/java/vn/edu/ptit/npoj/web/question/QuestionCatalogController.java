package vn.edu.ptit.npoj.web.question;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.application.question.QuestionCatalogService;
import vn.edu.ptit.npoj.application.attempt.ExamServerResolver;
import vn.edu.ptit.npoj.application.attempt.QuestionAccessService;
import vn.edu.ptit.npoj.domain.question.QuestionDetail;
import vn.edu.ptit.npoj.security.JudgePrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@Validated
@RestController
@RequestMapping("/api/v1/questions")
public class QuestionCatalogController {

    private final QuestionCatalogService service;
    private final QuestionAccessService accessService;
    private final ExamServerResolver serverResolver;

    public QuestionCatalogController(
            QuestionCatalogService service,
            QuestionAccessService accessService,
            ExamServerResolver serverResolver
    ) {
        this.service = service;
        this.accessService = accessService;
        this.serverResolver = serverResolver;
    }

    @GetMapping
    QuestionPageResponse search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String protocolType,
            @RequestParam(required = false) String level,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return QuestionPageResponse.from(
                service.search(keyword, protocolType, level, page, size)
        );
    }

    @GetMapping("/{alias}")
    QuestionDetail getByAlias(@PathVariable String alias) {
        return service.getByAlias(alias);
    }

    @PostMapping("/{alias}/access")
    QuestionAccessResponse access(
            @AuthenticationPrincipal JudgePrincipal principal,
            @PathVariable String alias
    ) {
        QuestionDetail question = service.getByAlias(alias);
        return QuestionAccessResponse.from(
                accessService.practice(principal.userId(), alias),
                serverResolver.resolve(question.protocolType())
        );
    }
}
