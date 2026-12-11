package com.suchakai.backend.client;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiClientTest {

    @Test
    void callsPrimaryModelAndFallsBackToGemini15FlashOnError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(builder, "test-key", "https://generativelanguage.googleapis.com");

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(content().string(containsString("\"responseMimeType\":\"application/json\"")))
                .andRespond(withServerError());

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andRespond(withSuccess("""
                        {
                          "candidates": [
                            { "content": { "parts": [ { "text": "{\\"summary\\":\\"ok\\"}" } ] } }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        String result = client.generateJsonContent("test prompt");

        assertThat(result).isEqualTo("{\"summary\":\"ok\"}");
        server.verify();
    }

    @Test
    void sendsSystemInstructionAndConversationHistoryForChat() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(builder, "test-key", "https://generativelanguage.googleapis.com");

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("\"systemInstruction\"")))
                .andExpect(content().string(containsString("\"maxOutputTokens\":500")))
                .andExpect(content().string(containsString("Previous answer")))
                .andExpect(content().string(containsString("Current question")))
                .andRespond(withSuccess("""
                        {
                          "candidates": [
                            { "content": { "parts": [ { "text": "Here is your answer ✓" } ] } }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        String reply = client.generateChat(
                "You are SuchakAI",
                List.of(
                        new GeminiClient.ChatTurn("user", "Hi"),
                        new GeminiClient.ChatTurn("model", "Previous answer")
                ),
                "Current question"
        );

        assertThat(reply).isEqualTo("Here is your answer ✓");
        server.verify();
    }
}
