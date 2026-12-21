package com.nqtmaster.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nqtmaster.config.AppProperties;
import com.nqtmaster.module.ai.AiProviderClient;
import com.nqtmaster.module.ai.GeminiApiClient;
import com.nqtmaster.module.ai.OpenAiApiClient;
import com.nqtmaster.module.ai.RoutingAiProviderClient;
import com.nqtmaster.module.question.DifficultyLevel;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiApiClientUnitTest {

    @Test
    void routesToOpenAiWhenEnabledAndParsesCodingProblem() {
        AppProperties props = new AppProperties();
        props.getAi().setProvider("auto");
        props.getAi().getOpenai().setEnabled(true);
        props.getAi().getOpenai().setApiKey("sk-test-key");
        props.getAi().getOpenai().setModel("gpt-4o-mini");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        String responseBody = """
                {
                  "choices": [
                    {
                      "message": {
                        "content": "{\\"title\\":\\"Rotated Array Search\\",\\"subtopic\\":\\"Binary Search\\",\\"problemStatement\\":\\"Find target in rotated array\\",\\"inputFormat\\":\\"N target\\",\\"outputFormat\\":\\"Index\\",\\"constraintsText\\":\\"1<=N<=10^5\\",\\"sampleExplanation\\":\\"Modified binary search\\",\\"expectedComplexity\\":\\"O(log N)\\",\\"starterCodeJava\\":\\"class Main{}\\",\\"starterCodePython\\":\\"print(0)\\",\\"starterCodeCpp\\":\\"int main(){}\\",\\"referenceSolutionJava\\":\\"class Main{}\\",\\"sampleCases\\":[{\\"inputData\\":\\"5 4\\\\n4 5 1 2 3\\",\\"expectedOutput\\":\\"0\\",\\"edgeCaseTag\\":\\"sample\\"}],\\"hiddenCases\\":[{\\"inputData\\":\\"3 9\\\\n1 2 3\\",\\"expectedOutput\\":\\"-1\\",\\"edgeCaseTag\\":\\"missing\\"}]}"
                      }
                    }
                  ]
                }
                """;

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(header("Authorization", "Bearer sk-test-key"))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        OpenAiApiClient openAiClient = new OpenAiApiClient(props, new ObjectMapper(), builder);
        GeminiApiClient geminiClient = new GeminiApiClient(props, new ObjectMapper(), RestClient.builder());
        RoutingAiProviderClient router = new RoutingAiProviderClient(props, openAiClient, geminiClient);

        assertThat(router.isAvailable()).isTrue();
        assertThat(router.providerName()).isEqualTo("OPENAI (gpt-4o-mini)");

        AiProviderClient.GeneratedCodingProblem problem =
                router.generateCodingProblem("Binary Search", DifficultyLevel.MEDIUM);

        assertThat(problem.title()).isEqualTo("Rotated Array Search");
        assertThat(problem.sampleCases()).hasSize(1);
        assertThat(problem.hiddenCases()).hasSize(1);
        server.verify();
    }
}
