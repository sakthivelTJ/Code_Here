package com.nqtmaster.module.question;

import com.nqtmaster.common.dto.PagedResponse;
import com.nqtmaster.module.question.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<QuestionResponse>> listQuestions(
            @RequestParam(required = false) ExamSection section,
            @RequestParam(required = false) DifficultyLevel difficulty,
            @RequestParam(required = false) QuestionStatus status,
            @RequestParam(required = false) SourceType sourceType,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication
    ) {
        boolean isAdmin = hasAdminRole(authentication);
        return ResponseEntity.ok(
                questionService.listQuestions(section, difficulty, status, sourceType, topic, search, page, size, isAdmin)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<QuestionResponse> getQuestion(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(questionService.getQuestion(id, hasAdminRole(authentication)));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryResponse>> listCategories(@RequestParam(required = false) ExamSection section) {
        return ResponseEntity.ok(questionService.getCategories(section));
    }

    @GetMapping("/stats")
    public ResponseEntity<QuestionBankStatsResponse> getStats() {
        return ResponseEntity.ok(questionService.getStats());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<QuestionResponse> createQuestion(
            @Valid @RequestBody CreateQuestionRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(questionService.createQuestion(request, authentication.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<QuestionResponse> updateQuestion(
            @PathVariable Long id,
            @Valid @RequestBody CreateQuestionRequest request
    ) {
        return ResponseEntity.ok(questionService.updateQuestion(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<QuestionResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request
    ) {
        return ResponseEntity.ok(questionService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteQuestion(@PathVariable Long id) {
        questionService.deleteQuestion(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/import/json")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BulkImportResultResponse> importJson(
            @Valid @RequestBody List<CreateQuestionRequest> requests,
            Authentication authentication
    ) {
        return ResponseEntity.ok(questionService.importJson(requests, authentication.getName()));
    }

    @PostMapping(value = "/import/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BulkImportResultResponse> importCsv(
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {
        return ResponseEntity.ok(questionService.importCsv(file, authentication.getName()));
    }

    private static boolean hasAdminRole(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
