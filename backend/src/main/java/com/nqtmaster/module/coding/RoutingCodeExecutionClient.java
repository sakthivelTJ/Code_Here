package com.nqtmaster.module.coding;

import com.nqtmaster.config.AppProperties;
import org.springframework.stereotype.Service;

/**
 * Primary CodeExecutionClient routing requests to OnlineCompiler or Judge0 based on configuration.
 */
@Service
public class RoutingCodeExecutionClient implements CodeExecutionClient {

    private final AppProperties appProperties;
    private final OnlineCompilerCodeExecutionClient onlineCompilerClient;
    private final Judge0CodeExecutionClient judge0Client;

    public RoutingCodeExecutionClient(
            AppProperties appProperties,
            OnlineCompilerCodeExecutionClient onlineCompilerClient,
            Judge0CodeExecutionClient judge0Client
    ) {
        this.appProperties = appProperties;
        this.onlineCompilerClient = onlineCompilerClient;
        this.judge0Client = judge0Client;
    }

    @Override
    public boolean isSandboxReady() {
        return switch (selectedProvider()) {
            case "onlinecompiler" -> onlineCompilerClient.isSandboxReady();
            case "judge0" -> judge0Client.isSandboxReady();
            default -> onlineCompilerClient.isSandboxReady() || judge0Client.isSandboxReady();
        };
    }

    @Override
    public ExecutionResult execute(ExecutionRequest request) {
        String provider = selectedProvider();
        if ("onlinecompiler".equals(provider)) {
            return onlineCompilerClient.execute(request);
        }
        if ("judge0".equals(provider)) {
            return judge0Client.execute(request);
        }
        if (onlineCompilerClient.isSandboxReady()) {
            return onlineCompilerClient.execute(request);
        }
        if (judge0Client.isSandboxReady()) {
            return judge0Client.execute(request);
        }
        return new ExecutionResult(
                false,
                CodingVerdict.SANDBOX_UNAVAILABLE,
                false,
                "SANDBOX_UNAVAILABLE",
                null,
                "Coding sandbox is disabled. Configure OnlineCompiler (ONLINECOMPILER_ENABLED=true) or Judge0 (JUDGE0_ENABLED=true).",
                null,
                null,
                null
        );
    }

    private String selectedProvider() {
        String raw = appProperties.getCoding().getProvider();
        return raw == null ? "auto" : raw.trim().toLowerCase();
    }
}
