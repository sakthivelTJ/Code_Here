package com.nqtmaster.module.ai;

import com.nqtmaster.module.ai.dto.AiExplanationResponse;
import com.nqtmaster.module.ai.dto.GenerateQuestionsRequest;
import com.nqtmaster.module.ai.dto.GenerationStatusResponse;
import com.nqtmaster.module.ai.dto.ValidationResultDto;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiGenerationService aiGenerationService;
    private final PatternAnalyzerService patternAnalyzerService;

    public AiController(
            AiGenerationService aiGenerationService,
            PatternAnalyzerService patternAnalyzerService
    ) {
        this.aiGenerationService = aiGenerationService;
        this.patternAnalyzerService = patternAnalyzerService;
    }

    @GetMapping("/generation-status")
    public ResponseEntity<GenerationStatusResponse> getStatus() {
        return ResponseEntity.ok(aiGenerationService.getStatus());
    }

    @GetMapping("/patterns")
    public ResponseEntity<List<PatternAnalyzerService.PatternProfile>> getPatterns() {
        return ResponseEntity.ok(patternAnalyzerService.getAllProfiles());
    }

    @PostMapping("/generate-questions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GenerationStatusResponse.LogDto> generateQuestions(
            @Valid @RequestBody GenerateQuestionsRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(aiGenerationService.generateAndValidateBatch(request, authentication.getName()));
    }

    @GetMapping("/validation-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ValidationResultDto>> getValidationLogs() {
        return ResponseEntity.ok(aiGenerationService.listValidationResults());
    }

    @PostMapping("/explanations")
    public ResponseEntity<AiExplanationResponse> getExplanation(@RequestParam Long questionId) {
        return ResponseEntity.ok(aiGenerationService.getOrGenerateExplanation(questionId));
    }
}
