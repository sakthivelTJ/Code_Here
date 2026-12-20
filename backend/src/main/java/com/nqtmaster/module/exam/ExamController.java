package com.nqtmaster.module.exam;

import com.nqtmaster.module.exam.dto.*;
import com.nqtmaster.module.generator.GeneratedQuestionSpec;
import com.nqtmaster.module.generator.QuantGeneratorRegistry;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Random;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamBuilderService examBuilderService;
    private final ExamExecutionService examExecutionService;
    private final QuantGeneratorRegistry quantGeneratorRegistry;

    public ExamController(
            ExamBuilderService examBuilderService,
            ExamExecutionService examExecutionService,
            QuantGeneratorRegistry quantGeneratorRegistry
    ) {
        this.examBuilderService = examBuilderService;
        this.examExecutionService = examExecutionService;
        this.quantGeneratorRegistry = quantGeneratorRegistry;
    }

    @GetMapping
    public ResponseEntity<List<ExamPackResponse>> listExams() {
        return ResponseEntity.ok(examBuilderService.listExamPacks());
    }

    @PostMapping("/generate")
    public ResponseEntity<GeneratedExamResponse> generateExam(
            @Valid @RequestBody GenerateExamRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(examBuilderService.generateExam(request, authentication.getName()));
    }

    @GetMapping("/{attemptId}/questions")
    public ResponseEntity<GeneratedExamResponse> getAttemptQuestions(
            @PathVariable Long attemptId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(examBuilderService.getAttemptQuestions(attemptId, authentication.getName()));
    }

    @GetMapping("/attempts")
    public ResponseEntity<List<ExamAttemptSummaryResponse>> listUserAttempts(Authentication authentication) {
        return ResponseEntity.ok(examBuilderService.listUserAttempts(authentication.getName()));
    }

    @PostMapping("/{attemptId}/start")
    public ResponseEntity<ExamSessionResponse> startOrResumeExam(
            @PathVariable Long attemptId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(examExecutionService.startOrResumeExam(attemptId, authentication.getName()));
    }

    @PostMapping("/{attemptId}/responses")
    public ResponseEntity<SaveResponseResult> saveResponse(
            @PathVariable Long attemptId,
            @Valid @RequestBody SaveResponseRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(examExecutionService.saveResponse(attemptId, request, authentication.getName()));
    }

    @PostMapping("/{attemptId}/advance-section")
    public ResponseEntity<ExamSessionResponse> advanceSection(
            @PathVariable Long attemptId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(examExecutionService.advanceSection(attemptId, authentication.getName()));
    }

    @PostMapping("/{attemptId}/proctor-events")
    public ResponseEntity<Void> logProctorEvent(
            @PathVariable Long attemptId,
            @Valid @RequestBody ProctorEventRequest request,
            Authentication authentication
    ) {
        examExecutionService.logProctorEvent(attemptId, request, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{attemptId}/submit")
    public ResponseEntity<ExamResultResponse> submitExam(
            @PathVariable Long attemptId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(examExecutionService.submitExam(attemptId, authentication.getName()));
    }

    @GetMapping("/{attemptId}/results")
    public ResponseEntity<ExamResultResponse> getResults(
            @PathVariable Long attemptId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(examExecutionService.getResults(attemptId, authentication.getName()));
    }

    @PostMapping("/generators/preview")
    public ResponseEntity<GeneratedQuestionSpec> previewQuantGenerator(
            @Valid @RequestBody QuantPreviewRequest request
    ) {
        long seed = request.seed() != null ? request.seed() : System.currentTimeMillis();
        return ResponseEntity.ok(
                quantGeneratorRegistry.generateSpec(
                        request.section(),
                        request.difficulty(),
                        request.topic(),
                        new Random(seed)
                )
        );
    }
}
