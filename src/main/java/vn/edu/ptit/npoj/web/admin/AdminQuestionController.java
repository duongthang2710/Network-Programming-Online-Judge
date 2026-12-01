package vn.edu.ptit.npoj.web.admin;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.application.question.AdminQuestionService;
import vn.edu.ptit.npoj.domain.question.AdminQuestionVersion;

@Validated
@RestController
@RequestMapping("/api/v1/admin/questions")
public class AdminQuestionController {
    private final AdminQuestionService service;

    public AdminQuestionController(AdminQuestionService service) {
        this.service = service;
    }

    @GetMapping("/{alias}/versions")
    List<AdminQuestionVersion> versions(@PathVariable String alias) {
        return service.versions(alias);
    }

    @GetMapping("/{alias}/versions/{version}")
    AdminQuestionVersion version(
            @PathVariable String alias,
            @PathVariable @Min(1) int version
    ) {
        return service.version(alias, version);
    }

    @PostMapping("/{alias}/versions")
    ResponseEntity<AdminQuestionVersion> createDraft(
            @PathVariable String alias,
            @Valid @RequestBody CreateQuestionVersionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createDraft(
                alias, request.statementHtml(), request.supportStatus()));
    }

    @PostMapping("/{alias}/versions/{version}/publish")
    AdminQuestionVersion publish(
            @PathVariable String alias,
            @PathVariable @Min(1) int version
    ) {
        return service.publish(alias, version);
    }
}
