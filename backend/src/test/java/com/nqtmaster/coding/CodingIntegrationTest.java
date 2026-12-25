package com.nqtmaster.coding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.module.ai.AiProviderClient;
import com.nqtmaster.module.coding.CodeExecutionClient;
import com.nqtmaster.module.coding.CodingLanguage;
import com.nqtmaster.module.coding.CodingVerdict;
import com.nqtmaster.module.coding.dto.RunCustomCodeRequest;
import com.nqtmaster.module.coding.dto.RunOrSubmitCodeRequest;
import com.nqtmaster.module.question.DifficultyLevel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CodingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CodeExecutionClient codeExecutionClient;

    @MockitoBean
    private AiProviderClient aiProviderClient;

    private String registerAndGetToken(String email) throws Exception {
        String regJson = String.format(
                "{\"fullName\":\"Coder Tester\",\"email\":\"%s\",\"password\":\"Password@123\"}",
                email
        );
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regJson))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void problemEndpointMasksHiddenCasesAndSubmitEvaluatesPartialAndFeedback() throws Exception {
        String token = registerAndGetToken("coder.partial@example.com");

        // Sample-only list
        MvcResult listRes = mockMvc.perform(get("/api/coding/problems")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].sampleTestCases", hasSize(1)))
                .andReturn();

        Long problemId = objectMapper.readTree(listRes.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        // Sample passes, hidden fails
        when(codeExecutionClient.isSandboxReady()).thenReturn(true);
        when(codeExecutionClient.execute(any()))
                .thenReturn(new CodeExecutionClient.ExecutionResult(
                        true, CodingVerdict.ACCEPTED, true, "Accepted", "3", null, null, 42, 32000
                ))
                .thenReturn(new CodeExecutionClient.ExecutionResult(
                        true, CodingVerdict.WRONG_ANSWER, false, "Wrong Answer", "4", null, null, 45, 32000
                ));

        String bruteForceJava = """
                public class Main {
                    public static void main(String[] args) {
                        for (int i = 0; i < n; i++) {
                            for (int j = i + 1; j < n; j++) {}
                        }
                    }
                }
                """;

        RunOrSubmitCodeRequest submitReq = new RunOrSubmitCodeRequest(
                problemId, null, CodingLanguage.JAVA_21, bruteForceJava
        );

        MvcResult submitRes = mockMvc.perform(post("/api/coding/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verdict").value("PARTIAL"))
                .andExpect(jsonPath("$.passedCases").value(1))
                .andExpect(jsonPath("$.totalCases").value(2))
                .andExpect(jsonPath("$.testResults", hasSize(2)))
                .andExpect(jsonPath("$.testResults[0].sample").value(true))
                .andExpect(jsonPath("$.testResults[0].inputData").isNotEmpty())
                .andExpect(jsonPath("$.testResults[1].sample").value(false))
                .andExpect(jsonPath("$.testResults[1].inputData").value(nullValue()))
                .andExpect(jsonPath("$.testResults[1].expectedOutput").value(nullValue()))
                .andExpect(jsonPath("$.testResults[1].actualOutput").value(nullValue()))
                .andReturn();

        JsonNode tree = objectMapper.readTree(submitRes.getResponse().getContentAsString());
        assertThat(tree.get("feedbackSummary").asText()).contains("1 out of 2");
        assertThat(tree.get("feedbackSummary").asText()).contains("duplicates");
        assertThat(tree.get("feedbackSummary").asText()).contains("HashMap");
    }

    @Test
    void sandboxUnavailableAndAcceptedFlowsWorkCleanly() throws Exception {
        String token = registerAndGetToken("coder.accepted@example.com");

        MvcResult listRes = mockMvc.perform(get("/api/coding/problems")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        Long problemId = objectMapper.readTree(listRes.getResponse().getContentAsString())
                .get(0).get("id").asLong();

        // 1. Sandbox unavailable
        when(codeExecutionClient.execute(any()))
                .thenReturn(new CodeExecutionClient.ExecutionResult(
                        false, CodingVerdict.SANDBOX_UNAVAILABLE, false, "SANDBOX_UNAVAILABLE",
                        null, "Judge0 disabled", null, null, null
                ));

        RunOrSubmitCodeRequest req = new RunOrSubmitCodeRequest(
                problemId, null, CodingLanguage.PYTHON_3, "print(3)"
        );

        mockMvc.perform(post("/api/coding/run")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verdict").value("SANDBOX_UNAVAILABLE"));

        // 2. All accepted
        when(codeExecutionClient.execute(any()))
                .thenReturn(new CodeExecutionClient.ExecutionResult(
                        true, CodingVerdict.ACCEPTED, true, "Accepted", "3", null, null, 20, 14000
                ))
                .thenReturn(new CodeExecutionClient.ExecutionResult(
                        true, CodingVerdict.ACCEPTED, true, "Accepted", "6", null, null, 22, 14000
                ));

        mockMvc.perform(post("/api/coding/submit")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verdict").value("ACCEPTED"))
                .andExpect(jsonPath("$.scoreAwarded").value(25.0))
                .andExpect(jsonPath("$.testResults[1].sample").value(false))
                .andExpect(jsonPath("$.testResults[1].inputData").isNotEmpty())
                .andExpect(jsonPath("$.testResults[1].expectedOutput").value("6"))
                .andExpect(jsonPath("$.testResults[1].actualOutput").value("6"));

        // Verify RUN did not pollute submission history (only 1 SUBMIT entry should exist)
        mockMvc.perform(get("/api/coding/problems/" + problemId + "/submissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].submissionMode").value("SUBMIT"));
    }

    @Test
    void generateProblemEndpointUsesGeminiAndPersistsProblem() throws Exception {
        String token = registerAndGetToken("coder.ai.gen@example.com");

        // When AI disabled -> 503 Service Unavailable
        when(aiProviderClient.isAvailable()).thenReturn(false);
        mockMvc.perform(post("/api/coding/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topic\":\"Binary Search\",\"difficulty\":\"MEDIUM\"}"))
                .andExpect(status().isServiceUnavailable());

        // When AI enabled -> 201 Created with sample cases returned and problem stored
        when(aiProviderClient.isAvailable()).thenReturn(true);
        when(aiProviderClient.providerName()).thenReturn("GOOGLE_GEMINI (test)");
        when(aiProviderClient.generateCodingProblem(eq("Binary Search"), eq(DifficultyLevel.MEDIUM), anyString()))
                .thenReturn(new AiProviderClient.GeneratedCodingProblem(
                        "First Occurrence in Sorted Array",
                        "Binary Search",
                        "Find the 0-based first index of target X in a sorted array, or -1.",
                        "First line N and X, second line N integers",
                        "Single integer index",
                        "1 <= N <= 10^5",
                        "Binary search left half when arr[mid] == X",
                        "O(log N) time, O(1) space",
                        "public class Main { public static void main(String[] a){} }",
                        "print(-1)",
                        "int main(){return 0;}",
                        "public class Main { public static void main(String[] a){} }",
                        java.util.List.of(new AiProviderClient.GeneratedCodingCase("5 4\n1 2 4 4 9", "2", "sample")),
                        java.util.List.of(new AiProviderClient.GeneratedCodingCase("3 7\n1 2 3", "-1", "missing"))
                ));

        mockMvc.perform(post("/api/coding/generate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topic\":\"Binary Search\",\"difficulty\":\"MEDIUM\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("First Occurrence in Sorted Array"))
                .andExpect(jsonPath("$.difficulty").value("MEDIUM"))
                .andExpect(jsonPath("$.sampleTestCases", hasSize(1)));
    }

    @Test
    void runCustomExecutesTransientlyWithoutSavingHistory() throws Exception {
        String token = registerAndGetToken("coder.custom@example.com");

        MvcResult listRes = mockMvc.perform(get("/api/coding/problems")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        Long problemId = objectMapper.readTree(listRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        when(codeExecutionClient.execute(any()))
                .thenReturn(new CodeExecutionClient.ExecutionResult(
                        true, CodingVerdict.WRONG_ANSWER, false, "Wrong Answer", "Yes", null, null, 18, 12000
                ));

        RunCustomCodeRequest req = new RunCustomCodeRequest(
                problemId, CodingLanguage.JAVA_21, "public class Main {}", "11", null
        );

        mockMvc.perform(post("/api/coding/run-custom")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verdict").value("ACCEPTED"))
                .andExpect(jsonPath("$.submissionMode").value("RUN"))
                .andExpect(jsonPath("$.testResults[0].actualOutput").value("Yes"));

        mockMvc.perform(get("/api/coding/problems/" + problemId + "/submissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
