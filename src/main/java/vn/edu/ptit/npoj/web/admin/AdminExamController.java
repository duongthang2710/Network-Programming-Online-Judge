package vn.edu.ptit.npoj.web.admin;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.application.exam.ExamService;
import vn.edu.ptit.npoj.domain.exam.ExamTemplate;
import vn.edu.ptit.npoj.domain.exam.AdminExamTemplate;
import vn.edu.ptit.npoj.web.exam.CreateExamTemplateRequest;
import vn.edu.ptit.npoj.domain.exam.ExamQuestionRandomFilter;

@RestController
@RequestMapping("/api/v1/admin/exams")
public class AdminExamController {
    private final ExamService service;
    public AdminExamController(ExamService service) { this.service = service; }

    @GetMapping
    List<AdminExamTemplate> templates() { return service.adminTemplates(); }

    @PostMapping
    ResponseEntity<ExamTemplate> create(@Valid @RequestBody CreateExamTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createTemplate(
                request.code(), request.title(), request.durationSeconds(), request.reviewPolicy(),
                request.selectionMode(), request.questionAliases(),
                request.randomSlots().stream().map(slot -> new ExamQuestionRandomFilter(
                        slot.protocolFamily(),
                        slot.protocolType()
                )).toList(),
                request.pointsEach()));
    }

    @PutMapping("/{templateId}")
    ExamTemplate update(
            @PathVariable UUID templateId,
            @Valid @RequestBody CreateExamTemplateRequest request
    ) {
        return service.updateTemplate(
                templateId,
                request.code(), request.title(), request.durationSeconds(), request.reviewPolicy(),
                request.selectionMode(), request.questionAliases(),
                request.randomSlots().stream().map(slot -> new ExamQuestionRandomFilter(
                        slot.protocolFamily(), slot.protocolType()
                )).toList(),
                request.pointsEach()
        );
    }

    @DeleteMapping("/{templateId}")
    ResponseEntity<Void> delete(@PathVariable UUID templateId) {
        service.deleteTemplate(templateId);
        return ResponseEntity.noContent().build();
    }
}
