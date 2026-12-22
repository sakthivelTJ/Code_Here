package com.nqtmaster.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.config.AppProperties;
import com.nqtmaster.module.ai.AiProviderClient;
import com.nqtmaster.module.ai.GeminiApiClient;
import com.nqtmaster.module.question.DifficultyLevel;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiApiClientUnitTest {

    @Test
    void discoversActiveModelAutomaticallyWhenConfiguredModelReturns404() {
        AppProperties props = new AppProperties();
        props.getAi().getGemini().setEnabled(true);
        props.getAi().getGemini().setApiKey("test-gemini-key");
        props.getAi().getGemini().setModel("gemini-2.0-flash");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // 1. Old configured model returns 404
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=test-gemini-key"))
                .andRespond(withResourceNotFound());

        // 2. Dynamic model discovery fetches active models for this key
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models?key=test-gemini-key"))
                .andRespond(withSuccess(
                        """
                        {
                          "models": [
                            {"name": "models/text-embedding-004", "supportedGenerationMethods": ["embedContent"]},
                            {"name": "models/gemini-3.8-flash", "supportedGenerationMethods": ["generateContent"]}
                          ]
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        // 3. Discovered model succeeds
        String candidatePayload = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"title\\":\\"Max Sum Subarray\\",\\"subtopic\\":\\"Prefix Sum\\",\\"problemStatement\\":\\"Find max prefix\\",\\"inputFormat\\":\\"N\\",\\"outputFormat\\":\\"Int\\",\\"constraintsText\\":\\"1<=N<=1000\\",\\"sampleExplanation\\":\\"Sum\\",\\"expectedComplexity\\":\\"O(N)\\",\\"starterCodeJava\\":\\"class Main{}\\",\\"starterCodePython\\":\\"print(1)\\",\\"starterCodeCpp\\":\\"int main(){}\\",\\"referenceSolutionJava\\":\\"class Main{}\\",\\"sampleCases\\":[{\\"inputData\\":\\"1\\",\\"expectedOutput\\":\\"1\\",\\"edgeCaseTag\\":\\"sample\\"}],\\"hiddenCases\\":[{\\"inputData\\":\\"2\\",\\"expectedOutput\\":\\"2\\",\\"edgeCaseTag\\":\\"hidden\\"}]}"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent?key=test-gemini-key"))
                .andRespond(withSuccess(candidatePayload, MediaType.APPLICATION_JSON));

        GeminiApiClient client = new GeminiApiClient(props, new ObjectMapper(), builder);
        AiProviderClient.GeneratedCodingProblem problem =
                client.generateCodingProblem("Prefix Sum", DifficultyLevel.EASY);

        assertThat(problem.title()).isEqualTo("Max Sum Subarray");
        assertThat(client.providerName()).contains("gemini-3.8-flash");
        server.verify();
    }

    @Test
    void failsOverToFallbackModelWhenPrimaryModelReturns503() {
        AppProperties props = new AppProperties();
        props.getAi().getGemini().setEnabled(true);
        props.getAi().getGemini().setApiKey("test-gemini-key");
        props.getAi().getGemini().setModel("gemini-3.8-flash");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // Primary model overloaded (immediate failover on 503)
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent?key=test-gemini-key"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE).body("{\"error\":{\"message\":\"High demand\"}}"));

        // Discover alternate model
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models?key=test-gemini-key"))
                .andRespond(withSuccess(
                        """
                        {
                          "models": [
                            {"name": "models/gemini-3.8-flash", "supportedGenerationMethods": ["generateContent"]},
                            {"name": "models/gemini-3.5-flash-lite", "supportedGenerationMethods": ["generateContent"]}
                          ]
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        String candidatePayload = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"title\\":\\"Two Sum Variations\\",\\"subtopic\\":\\"Arrays\\",\\"problemStatement\\":\\"Find pairs\\",\\"inputFormat\\":\\"N\\",\\"outputFormat\\":\\"Int\\",\\"constraintsText\\":\\"1<=N<=1000\\",\\"sampleExplanation\\":\\"Map\\",\\"expectedComplexity\\":\\"O(N)\\",\\"starterCodeJava\\":\\"class Main{}\\",\\"starterCodePython\\":\\"print(1)\\",\\"starterCodeCpp\\":\\"int main(){}\\",\\"referenceSolutionJava\\":\\"class Main{}\\",\\"sampleCases\\":[{\\"inputData\\":\\"1\\",\\"expectedOutput\\":\\"1\\",\\"edgeCaseTag\\":\\"sample\\"}],\\"hiddenCases\\":[{\\"inputData\\":\\"2\\",\\"expectedOutput\\":\\"2\\",\\"edgeCaseTag\\":\\"hidden\\"}]}"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=test-gemini-key"))
                .andRespond(withSuccess(candidatePayload, MediaType.APPLICATION_JSON));

        GeminiApiClient client = new GeminiApiClient(props, new ObjectMapper(), builder);
        AiProviderClient.GeneratedCodingProblem problem =
                client.generateCodingProblem("Arrays", DifficultyLevel.EASY);

        assertThat(problem.title()).isEqualTo("Two Sum Variations");
        server.verify();
    }

    @Test
    void stripsThinkingConfigAutomaticallyIfModelRejectsItWith400() {
        AppProperties props = new AppProperties();
        props.getAi().getGemini().setEnabled(true);
        props.getAi().getGemini().setApiKey("test-gemini-key");
        props.getAi().getGemini().setModel("gemini-2.5-flash");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=test-gemini-key"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .body("{\"error\":{\"message\":\"Unknown name \\\"thinkingConfig\\\" at 'generation_config'\"}}"));

        String candidatePayload = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"title\\":\\"Fast Prefix Array\\",\\"subtopic\\":\\"Arrays\\",\\"problemStatement\\":\\"Compute sums\\",\\"inputFormat\\":\\"N\\",\\"outputFormat\\":\\"Int\\",\\"constraintsText\\":\\"1<=N<=1000\\",\\"sampleExplanation\\":\\"Loop\\",\\"expectedComplexity\\":\\"O(N)\\",\\"starterCodeJava\\":\\"class Main{}\\",\\"starterCodePython\\":\\"print(1)\\",\\"starterCodeCpp\\":\\"int main(){}\\",\\"referenceSolutionJava\\":\\"class Main{}\\",\\"sampleCases\\":[{\\"inputData\\":\\"1\\",\\"expectedOutput\\":\\"1\\",\\"edgeCaseTag\\":\\"sample\\"}],\\"hiddenCases\\":[{\\"inputData\\":\\"2\\",\\"expectedOutput\\":\\"2\\",\\"edgeCaseTag\\":\\"hidden\\"}]}"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=test-gemini-key"))
                .andRespond(withSuccess(candidatePayload, MediaType.APPLICATION_JSON));

        GeminiApiClient client = new GeminiApiClient(props, new ObjectMapper(), builder);
        AiProviderClient.GeneratedCodingProblem problem =
                client.generateCodingProblem("Arrays", DifficultyLevel.EASY);

        assertThat(problem.title()).isEqualTo("Fast Prefix Array");
        server.verify();
    }

    @Test
    void retriesGeneric400WithoutResponseMimeTypeOnFlashLite() {
        AppProperties props = new AppProperties();
        props.getAi().getGemini().setEnabled(true);
        props.getAi().getGemini().setApiKey("test-gemini-key");
        props.getAi().getGemini().setModel("gemini-3.5-flash-lite");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=test-gemini-key"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .body("{\"error\":{\"message\":\"Request contains an invalid argument.\"}}"));

        String candidatePayload = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "```json\\n{\\"title\\":\\"Array Peak\\",\\"subtopic\\":\\"Arrays\\",\\"problemStatement\\":\\"Find peak\\",\\"inputFormat\\":\\"N\\",\\"outputFormat\\":\\"Int\\",\\"constraintsText\\":\\"1<=N<=1000\\",\\"sampleExplanation\\":\\"Scan\\",\\"expectedComplexity\\":\\"O(N)\\",\\"sampleCases\\":[{\\"inputData\\":\\"1\\",\\"expectedOutput\\":\\"1\\",\\"edgeCaseTag\\":\\"sample\\"}],\\"hiddenCases\\":[{\\"inputData\\":\\"2\\",\\"expectedOutput\\":\\"2\\",\\"edgeCaseTag\\":\\"hidden\\"}]}\\n```"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=test-gemini-key"))
                .andRespond(withSuccess(candidatePayload, MediaType.APPLICATION_JSON));

        GeminiApiClient client = new GeminiApiClient(props, new ObjectMapper(), builder);
        AiProviderClient.GeneratedCodingProblem problem =
                client.generateCodingProblem("Arrays", DifficultyLevel.EASY);

        assertThat(problem.title()).isEqualTo("Array Peak");
        server.verify();
    }
}
