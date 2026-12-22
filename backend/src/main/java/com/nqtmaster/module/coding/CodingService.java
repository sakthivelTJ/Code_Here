package com.nqtmaster.module.coding;

import com.nqtmaster.common.exception.ApiException;
import com.nqtmaster.common.exception.ResourceNotFoundException;
import com.nqtmaster.module.analytics.AdaptiveDifficultyService;
import com.nqtmaster.module.coding.dto.CodingProblemResponse;
import com.nqtmaster.module.coding.dto.CodingSubmissionResponse;
import com.nqtmaster.module.coding.dto.RunCustomCodeRequest;
import com.nqtmaster.module.coding.dto.RunOrSubmitCodeRequest;
import com.nqtmaster.module.user.User;
import com.nqtmaster.module.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class CodingService {

    private final CodingProblemRepository problemRepository;
    private final CodingTestCaseRepository testCaseRepository;
    private final CodingSubmissionRepository submissionRepository;
    private final UserRepository userRepository;
    private final CodeExecutionClient executionClient;
    private final CodingFeedbackService feedbackService;
    private final AdaptiveDifficultyService adaptiveDifficultyService;

    public CodingService(
            CodingProblemRepository problemRepository,
            CodingTestCaseRepository testCaseRepository,
            CodingSubmissionRepository submissionRepository,
            UserRepository userRepository,
            CodeExecutionClient executionClient,
            CodingFeedbackService feedbackService,
            AdaptiveDifficultyService adaptiveDifficultyService
    ) {
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.submissionRepository = submissionRepository;
        this.userRepository = userRepository;
        this.executionClient = executionClient;
        this.feedbackService = feedbackService;
        this.adaptiveDifficultyService = adaptiveDifficultyService;
    }

    @Transactional(readOnly = true)
    public List<CodingProblemResponse> listProblems() {
        return problemRepository.findAllByOrderByIdAsc().stream()
                .map(cp -> CodingProblemResponse.from(
                        cp,
                        testCaseRepository.findByCodingProblemIdAndIsSampleTrueOrderByDisplayOrderAsc(cp.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public CodingProblemResponse getProblem(Long problemId) {
        CodingProblem cp = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Coding problem not found: " + problemId));
        List<CodingTestCase> samples = testCaseRepository
                .findByCodingProblemIdAndIsSampleTrueOrderByDisplayOrderAsc(cp.getId());
        return CodingProblemResponse.from(cp, samples);
    }

    @Transactional
    public CodingSubmissionResponse runSampleTests(RunOrSubmitCodeRequest req, String email) {
        return evaluate(req, SubmissionMode.RUN, email);
    }

    @Transactional(readOnly = true)
    public CodingSubmissionResponse runCustomTest(RunCustomCodeRequest req, String email) {
        User user = findUser(email);
        CodingProblem cp = problemRepository.findById(req.problemId())
                .orElseThrow(() -> new ResourceNotFoundException("Coding problem not found: " + req.problemId()));

        String stdin = req.customInput() != null ? req.customInput() : "";
        String expected = req.expectedOutput() != null ? req.expectedOutput().trim() : "";
        boolean hasExpected = !expected.isBlank();

        CodeExecutionClient.ExecutionResult execRes = executionClient.execute(
                new CodeExecutionClient.ExecutionRequest(
                        req.language(),
                        req.sourceCode(),
                        stdin,
                        expected,
                        cp.getTimeLimitMs(),
                        cp.getMemoryLimitKb()
                )
        );

        CodingVerdict verdict;
        boolean passed;
        String statusLabel;
        if (!execRes.sandboxAvailable()) {
            verdict = CodingVerdict.SANDBOX_UNAVAILABLE;
            passed = false;
            statusLabel = "SANDBOX_UNAVAILABLE";
        } else if (execRes.verdict() == CodingVerdict.COMPILATION_ERROR
                || execRes.verdict() == CodingVerdict.RUNTIME_ERROR
                || execRes.verdict() == CodingVerdict.TIME_LIMIT_EXCEEDED) {
            verdict = execRes.verdict();
            passed = false;
            statusLabel = execRes.statusLabel();
        } else if (hasExpected) {
            verdict = execRes.verdict();
            passed = execRes.passed();
            statusLabel = execRes.statusLabel();
        } else {
            verdict = CodingVerdict.ACCEPTED;
            passed = true;
            statusLabel = "Executed";
        }

        CodingTestCase syntheticCase = new CodingTestCase();
        syntheticCase.setCodingProblem(cp);
        syntheticCase.setInputData(stdin);
        syntheticCase.setExpectedOutput(hasExpected ? expected : "(not specified)");
        syntheticCase.setSample(true);

        CodingTestResult tr = new CodingTestResult();
        tr.setTestCase(syntheticCase);
        tr.setSample(true);
        tr.setPassed(passed);
        tr.setStatusLabel(statusLabel);
        tr.setRuntimeMs(execRes.runtimeMs());
        tr.setMemoryKb(execRes.memoryKb());
        tr.setActualOutput(execRes.stdout());
        tr.setErrorMessage(execRes.stderr());

        CodingSubmission submission = new CodingSubmission();
        submission.setUser(user);
        submission.setCodingProblem(cp);
        submission.setLanguage(req.language());
        submission.setSourceCode(req.sourceCode());
        submission.setSubmissionMode(SubmissionMode.RUN);
        submission.setVerdict(verdict);
        submission.setPassedCases(passed ? 1 : 0);
        submission.setTotalCases(1);
        submission.setScoreAwarded(BigDecimal.ZERO);
        submission.setMaxScore(cp.getQuestion().getMarks());
        submission.setMaxRuntimeMs(execRes.runtimeMs());
        submission.setMaxMemoryKb(execRes.memoryKb());
        submission.setCompileOutput(execRes.compileOutput());
        submission.setFeedbackSummary(
                hasExpected
                        ? (passed ? "Custom test matched your expected output." : "Custom output did not match expected output.")
                        : "Custom input executed cleanly without saving to submission history."
        );

        return CodingSubmissionResponse.from(submission, List.of(tr));
    }

    @Transactional
    public CodingSubmissionResponse submitSolution(RunOrSubmitCodeRequest req, String email) {
        return evaluate(req, SubmissionMode.SUBMIT, email);
    }

    @Transactional(readOnly = true)
    public CodingSubmissionResponse getSubmission(Long submissionId, String email) {
        User user = findUser(email);
        CodingSubmission sub = submissionRepository.findByIdAndUserId(submissionId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found: " + submissionId));
        return CodingSubmissionResponse.from(sub, sub.getTestResults());
    }

    @Transactional(readOnly = true)
    public List<CodingSubmissionResponse> listSubmissionsForProblem(Long problemId, String email) {
        User user = findUser(email);
        return submissionRepository
                .findByUserIdAndCodingProblemIdAndSubmissionModeOrderBySubmittedAtDesc(
                        user.getId(), problemId, SubmissionMode.SUBMIT
                )
                .stream()
                .map(sub -> CodingSubmissionResponse.from(sub, List.of()))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isSandboxReady() {
        return executionClient.isSandboxReady();
    }

    private CodingSubmissionResponse evaluate(RunOrSubmitCodeRequest req, SubmissionMode mode, String email) {
        User user = findUser(email);
        CodingProblem cp = problemRepository.findById(req.problemId())
                .orElseThrow(() -> new ResourceNotFoundException("Coding problem not found: " + req.problemId()));

        List<CodingTestCase> casesToRun = (mode == SubmissionMode.RUN)
                ? testCaseRepository.findByCodingProblemIdAndIsSampleTrueOrderByDisplayOrderAsc(cp.getId())
                : testCaseRepository.findByCodingProblemIdOrderByDisplayOrderAsc(cp.getId());

        if (casesToRun.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No test cases configured for this coding problem.");
        }

        CodingSubmission submission = new CodingSubmission();
        submission.setUser(user);
        submission.setCodingProblem(cp);
        submission.setAttemptId(req.attemptId());
        submission.setLanguage(req.language());
        submission.setSourceCode(req.sourceCode());
        submission.setSubmissionMode(mode);
        submission.setTotalCases(casesToRun.size());
        submission.setMaxScore(cp.getQuestion().getMarks());

        int passedCount = 0;
        int totalWeight = 0;
        int passedWeight = 0;
        Integer maxRuntime = null;
        Integer maxMemory = null;
        String compileOut = null;
        CodingVerdict worstVerdict = CodingVerdict.ACCEPTED;
        List<String> failedTags = new ArrayList<>();
        List<CodingTestResult> resultEntities = new ArrayList<>();

        for (CodingTestCase tc : casesToRun) {
            totalWeight += tc.getWeight();

            CodeExecutionClient.ExecutionResult execRes = executionClient.execute(
                    new CodeExecutionClient.ExecutionRequest(
                            req.language(),
                            req.sourceCode(),
                            tc.getInputData(),
                            tc.getExpectedOutput(),
                            cp.getTimeLimitMs(),
                            cp.getMemoryLimitKb()
                    )
            );

            if (!execRes.sandboxAvailable()) {
                worstVerdict = CodingVerdict.SANDBOX_UNAVAILABLE;
                compileOut = execRes.stderr();
                CodingTestResult tr = new CodingTestResult();
                tr.setSubmission(submission);
                tr.setTestCase(tc);
                tr.setSample(tc.isSample());
                tr.setPassed(false);
                tr.setStatusLabel("SANDBOX_UNAVAILABLE");
                tr.setErrorMessage(execRes.stderr());
                resultEntities.add(tr);
                break;
            }

            if (execRes.compileOutput() != null && !execRes.compileOutput().isBlank()) {
                compileOut = execRes.compileOutput();
            }
            if (execRes.runtimeMs() != null) {
                maxRuntime = maxRuntime == null ? execRes.runtimeMs() : Math.max(maxRuntime, execRes.runtimeMs());
            }
            if (execRes.memoryKb() != null) {
                maxMemory = maxMemory == null ? execRes.memoryKb() : Math.max(maxMemory, execRes.memoryKb());
            }

            CodingTestResult tr = new CodingTestResult();
            tr.setSubmission(submission);
            tr.setTestCase(tc);
            tr.setSample(tc.isSample());
            tr.setPassed(execRes.passed());
            tr.setStatusLabel(execRes.statusLabel());
            tr.setRuntimeMs(execRes.runtimeMs());
            tr.setMemoryKb(execRes.memoryKb());
            tr.setActualOutput(execRes.stdout());
            tr.setErrorMessage(execRes.stderr());
            resultEntities.add(tr);

            if (execRes.passed()) {
                passedCount++;
                passedWeight += tc.getWeight();
            } else {
                if (tc.getEdgeCaseTag() != null) {
                    failedTags.add(tc.getEdgeCaseTag());
                }
                if (execRes.verdict() == CodingVerdict.COMPILATION_ERROR) {
                    worstVerdict = CodingVerdict.COMPILATION_ERROR;
                    break;
                }
                if (worstVerdict == CodingVerdict.ACCEPTED) {
                    worstVerdict = execRes.verdict();
                }
            }
        }

        CodingVerdict finalVerdict;
        if (worstVerdict == CodingVerdict.SANDBOX_UNAVAILABLE
                || worstVerdict == CodingVerdict.COMPILATION_ERROR) {
            finalVerdict = worstVerdict;
        } else if (passedCount == casesToRun.size()) {
            finalVerdict = CodingVerdict.ACCEPTED;
        } else if (passedCount > 0 && cp.isPartialScoringEnabled() && mode == SubmissionMode.SUBMIT) {
            finalVerdict = CodingVerdict.PARTIAL;
        } else {
            finalVerdict = worstVerdict != CodingVerdict.ACCEPTED ? worstVerdict : CodingVerdict.WRONG_ANSWER;
        }

        BigDecimal scoreAwarded = BigDecimal.ZERO;
        if (mode == SubmissionMode.SUBMIT && finalVerdict != CodingVerdict.SANDBOX_UNAVAILABLE && totalWeight > 0) {
            if (passedCount == casesToRun.size()) {
                scoreAwarded = cp.getQuestion().getMarks();
            } else if (cp.isPartialScoringEnabled()) {
                scoreAwarded = cp.getQuestion().getMarks()
                        .multiply(BigDecimal.valueOf(passedWeight))
                        .divide(BigDecimal.valueOf(totalWeight), 2, RoundingMode.HALF_UP);
            }
        }

        String feedback = feedbackService.analyzeSubmission(
                cp, req.language(), req.sourceCode(), finalVerdict, passedCount, casesToRun.size(), failedTags
        );

        submission.setVerdict(finalVerdict);
        submission.setPassedCases(passedCount);
        submission.setScoreAwarded(scoreAwarded);
        submission.setMaxRuntimeMs(maxRuntime);
        submission.setMaxMemoryKb(maxMemory);
        submission.setCompileOutput(compileOut);
        submission.setFeedbackSummary(feedback);

        // Run Code evaluates sample cases transiently and must NOT be saved into Submission History
        if (mode == SubmissionMode.RUN) {
            return CodingSubmissionResponse.from(submission, resultEntities);
        }

        submission.getTestResults().addAll(resultEntities);
        CodingSubmission saved = submissionRepository.save(submission);
        adaptiveDifficultyService.recordCodingOutcome(user, finalVerdict, passedCount, casesToRun.size());
        return CodingSubmissionResponse.from(saved, saved.getTestResults());
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
