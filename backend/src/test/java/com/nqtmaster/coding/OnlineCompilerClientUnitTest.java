package com.nqtmaster.coding;

import com.nqtmaster.config.AppProperties;
import com.nqtmaster.module.coding.CodeExecutionClient;
import com.nqtmaster.module.coding.CodingLanguage;
import com.nqtmaster.module.coding.CodingVerdict;
import com.nqtmaster.module.coding.Judge0CodeExecutionClient;
import com.nqtmaster.module.coding.OnlineCompilerCodeExecutionClient;
import com.nqtmaster.module.coding.RoutingCodeExecutionClient;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OnlineCompilerClientUnitTest {

    @Test
    void routesAndEvaluatesOnlineCompilerResponses() {
        AppProperties props = new AppProperties();
        props.getCoding().setProvider("auto");
        props.getCoding().getOnlineCompiler().setEnabled(true);
        props.getCoding().getOnlineCompiler().setApiUrl("https://api.onlinecompiler.io/api/run-code-sync/");
        props.getCoding().getOnlineCompiler().setApiKey("test-api-key");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://api.onlinecompiler.io/api/run-code-sync/"))
                .andExpect(header("Authorization", "test-api-key"))
                .andRespond(withSuccess(
                        "{\"output\":\"42\\n\",\"error\":\"\",\"status\":\"success\",\"exit_code\":0,\"time\":\"0.4919\",\"memory\":\"235668\"}",
                        MediaType.APPLICATION_JSON
                ));

        server.expect(requestTo("https://api.onlinecompiler.io/api/run-code-sync/"))
                .andRespond(withSuccess(
                        "{\"output\":\"\",\"error\":\"Main.java:1: error: illegal start\\ncompilation failed\",\"status\":\"error\",\"exit_code\":1,\"time\":\"0.40\",\"memory\":\"200000\"}",
                        MediaType.APPLICATION_JSON
                ));

        OnlineCompilerCodeExecutionClient ocClient = new OnlineCompilerCodeExecutionClient(props, builder);
        Judge0CodeExecutionClient j0Client = new Judge0CodeExecutionClient(props, RestClient.builder());
        RoutingCodeExecutionClient router = new RoutingCodeExecutionClient(props, ocClient, j0Client);

        assertThat(router.isSandboxReady()).isTrue();

        CodeExecutionClient.ExecutionResult accepted = router.execute(
                new CodeExecutionClient.ExecutionRequest(
                        CodingLanguage.JAVA_21,
                        "public class Main {}",
                        "21",
                        "42",
                        2000,
                        256000
                )
        );
        assertThat(accepted.sandboxAvailable()).isTrue();
        assertThat(accepted.passed()).isTrue();
        assertThat(accepted.verdict()).isEqualTo(CodingVerdict.ACCEPTED);
        assertThat(accepted.runtimeMs()).isEqualTo(492);
        assertThat(accepted.memoryKb()).isEqualTo(235668);

        CodeExecutionClient.ExecutionResult compileErr = router.execute(
                new CodeExecutionClient.ExecutionRequest(
                        CodingLanguage.JAVA_21,
                        "broken",
                        "",
                        "42",
                        2000,
                        256000
                )
        );
        assertThat(compileErr.sandboxAvailable()).isTrue();
        assertThat(compileErr.passed()).isFalse();
        assertThat(compileErr.verdict()).isEqualTo(CodingVerdict.COMPILATION_ERROR);

        server.verify();
    }

    @Test
    void retriesOnceOnThrottle429SoRepeatedRunsCompileCleanly() {
        AppProperties props = new AppProperties();
        props.getCoding().setProvider("onlinecompiler");
        props.getCoding().getOnlineCompiler().setEnabled(true);
        props.getCoding().getOnlineCompiler().setApiUrl("https://api.onlinecompiler.io/api/run-code-sync/");
        props.getCoding().getOnlineCompiler().setApiKey("test-api-key");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://api.onlinecompiler.io/api/run-code-sync/"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        server.expect(requestTo("https://api.onlinecompiler.io/api/run-code-sync/"))
                .andRespond(withSuccess(
                        "{\"output\":\"10\\n\",\"error\":\"\",\"status\":\"success\",\"exit_code\":0,\"time\":\"0.12\",\"memory\":\"12000\"}",
                        MediaType.APPLICATION_JSON
                ));

        OnlineCompilerCodeExecutionClient client = new OnlineCompilerCodeExecutionClient(props, builder);
        CodeExecutionClient.ExecutionResult res = client.execute(
                new CodeExecutionClient.ExecutionRequest(
                        CodingLanguage.JAVA_21,
                        "public class Main { public static void main(String[] a) { System.out.println(10); } }",
                        "",
                        "10",
                        2000,
                        256000
                )
        );

        assertThat(res.sandboxAvailable()).isTrue();
        assertThat(res.passed()).isTrue();
        assertThat(res.verdict()).isEqualTo(CodingVerdict.ACCEPTED);
        server.verify();
    }
}
