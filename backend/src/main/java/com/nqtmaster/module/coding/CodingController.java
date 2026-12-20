package com.nqtmaster.module.coding;

import com.nqtmaster.module.coding.dto.CodingProblemResponse;
import com.nqtmaster.module.coding.dto.CodingSubmissionResponse;
import com.nqtmaster.module.coding.dto.RunOrSubmitCodeRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coding")
public class CodingController {

    private final CodingService codingService;

    public CodingController(CodingService codingService) {
        this.codingService = codingService;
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

    @PostMapping("/run")
    public ResponseEntity<CodingSubmissionResponse> runSampleTests(
            @Valid @RequestBody RunOrSubmitCodeRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(codingService.runSampleTests(request, authentication.getName()));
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
