package vn.edu.ptit.npoj.web.admin;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.ptit.npoj.application.exam.ExamService;
import vn.edu.ptit.npoj.domain.exam.ExamTemplate;
import vn.edu.ptit.npoj.web.exam.CreateExamTemplateRequest;
import vn.edu.ptit.npoj.domain.exam.ExamQuestionRandomFilter;

@RestController
@RequestMapping("/api/v1/admin/exams")
public class AdminExamController {
    private final ExamService service;
    public AdminExamController(ExamService service) { this.service = service; }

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
}
