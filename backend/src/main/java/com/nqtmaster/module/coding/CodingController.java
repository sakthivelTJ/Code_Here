package com.nqtmaster.module.coding;

import com.nqtmaster.module.coding.dto.CodingProblemResponse;
import com.nqtmaster.module.coding.dto.CodingSubmissionResponse;
import com.nqtmaster.module.coding.dto.GenerateCodingProblemRequest;
import com.nqtmaster.module.coding.dto.RunCustomCodeRequest;
import com.nqtmaster.module.coding.dto.RunOrSubmitCodeRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coding")
public class CodingController {

    private final CodingService codingService;
    private final CodingGenerationService codingGenerationService;

    public CodingController(CodingService codingService, CodingGenerationService codingGenerationService) {
        this.codingService = codingService;
        this.codingGenerationService = codingGenerationService;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> sandboxStatus() {
        return ResponseEntity.ok(Map.of(
                "sandboxReady", codingService.isSandboxReady()
        ));
    }

    @GetMapping("/problems")
    public ResponseEntity<List<CodingProblemResponse>> listProblems() {
        return ResponseEntity.ok(codingService.listProblems());
    }

    @GetMapping("/problems/{problemId}")
    public ResponseEntity<CodingProblemResponse> getProblem(@PathVariable Long problemId) {
        return ResponseEntity.ok(codingService.getProblem(problemId));
    }

    @PostMapping("/generate")
    public ResponseEntity<CodingProblemResponse> generateProblem(
            @Valid @RequestBody GenerateCodingProblemRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(codingGenerationService.generateForTopicAndDifficulty(request, authentication.getName()));
    }

    @PostMapping("/run")
    public ResponseEntity<CodingSubmissionResponse> runSampleTests(
            @Valid @RequestBody RunOrSubmitCodeRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(codingService.runSampleTests(request, authentication.getName()));
    }

    @PostMapping("/run-custom")
    public ResponseEntity<CodingSubmissionResponse> runCustomTest(
            @Valid @RequestBody RunCustomCodeRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(codingService.runCustomTest(request, authentication.getName()));
    }

    @PostMapping("/submit")
    public ResponseEntity<CodingSubmissionResponse> submitSolution(
            @Valid @RequestBody RunOrSubmitCodeRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(codingService.submitSolution(request, authentication.getName()));
    }

    @GetMapping("/submissions/{submissionId}")
    public ResponseEntity<CodingSubmissionResponse> getSubmission(
            @PathVariable Long submissionId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(codingService.getSubmission(submissionId, authentication.getName()));
    }

    @GetMapping("/problems/{problemId}/submissions")
    public ResponseEntity<List<CodingSubmissionResponse>> listSubmissions(
            @PathVariable Long problemId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(codingService.listSubmissionsForProblem(problemId, authentication.getName()));
    }
}
