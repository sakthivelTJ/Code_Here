package com.nqtmaster.coding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.module.coding.CodeExecutionClient;
import com.nqtmaster.module.coding.CodingLanguage;
import com.nqtmaster.module.coding.CodingVerdict;
import com.nqtmaster.module.coding.dto.RunOrSubmitCodeRequest;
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
                .andExpect(jsonPath("$.scoreAwarded").value(25.0));
    }
}
