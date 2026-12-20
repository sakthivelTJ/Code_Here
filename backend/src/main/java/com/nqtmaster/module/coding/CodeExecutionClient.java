package com.nqtmaster.module.coding;

public interface CodeExecutionClient {

    record ExecutionRequest(
            CodingLanguage language,
            String sourceCode,
            String stdin,
            String expectedOutput,
            int timeLimitMs,
            int memoryLimitKb
    ) {
    }

    record ExecutionResult(
            boolean sandboxAvailable,
            CodingVerdict verdict,
            boolean passed,
            String statusLabel,
            String stdout,
            String stderr,
            String compileOutput,
            Integer runtimeMs,
            Integer memoryKb
    ) {
    }

    boolean isSandboxReady();

    ExecutionResult execute(ExecutionRequest request);
}
