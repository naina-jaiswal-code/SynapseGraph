package com.synapsegraph.ai.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenAiLlmClientTest {

    private MockRestServiceServer server;
    private RestClient restClient;
    private OpenAiLlmClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.openai.com");
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
    }

    private OpenAiLlmClient createClient(String apiKey) {
        return new OpenAiLlmClient(restClient, "gpt-4o", apiKey);
    }

    @Test
    @DisplayName("complete returns content and tokens from OpenAI response")
    void complete_returnsContentAndTokens() {
        client = createClient("sk-test-key");
        String responseBody = """
                {
                  "choices": [
                    {
                      "message": {
                        "role": "assistant",
                        "content": "This developer is a strong match."
                      },
                      "finish_reason": "stop"
                    }
                  ],
                  "usage": {
                    "prompt_tokens": 100,
                    "completion_tokens": 50,
                    "total_tokens": 150
                  }
                }
                """;

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        LlmRequest request = LlmRequest.of("Explain match", "You are an expert advisor.");
        LlmResponse response = client.complete(request);

        assertEquals("This developer is a strong match.", response.content());
        assertEquals("openai", response.provider());
        assertEquals(150, response.tokensUsed());
        assertTrue(response.durationMs() >= 0);
        server.verify();
    }

    @Test
    @DisplayName("complete returns empty response when OpenAI returns null body")
    void complete_returnsEmptyOnNullResponse() {
        client = createClient("sk-test-key");

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());

        LlmRequest request = LlmRequest.of("test prompt");
        LlmResponse response = client.complete(request);

        assertTrue(response.isEmpty());
        assertEquals("openai", response.provider());
    }

    @Test
    @DisplayName("complete handles response with no choices gracefully")
    void complete_handlesNoChoices() {
        client = createClient("sk-test-key");
        String responseBody = """
                {
                  "choices": [],
                  "usage": {"total_tokens": 0}
                }
                """;

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        LlmRequest request = LlmRequest.of("test prompt");
        LlmResponse response = client.complete(request);

        assertTrue(response.isEmpty());
    }

    @Test
    @DisplayName("complete handles response with no usage field")
    void complete_handlesNoUsage() {
        client = createClient("sk-test-key");
        String responseBody = """
                {
                  "choices": [
                    {
                      "message": {
                        "role": "assistant",
                        "content": "Good match."
                      }
                    }
                  ]
                }
                """;

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        LlmRequest request = LlmRequest.of("test prompt");
        LlmResponse response = client.complete(request);

        assertEquals("Good match.", response.content());
        assertEquals(0, response.tokensUsed());
    }

    @Test
    @DisplayName("completeAsync returns same result as complete")
    void completeAsync_returnsResult() throws Exception {
        client = createClient("sk-test-key");
        String responseBody = """
                {
                  "choices": [
                    {
                      "message": {
                        "role": "assistant",
                        "content": "Async result."
                      }
                    }
                  ],
                  "usage": {"total_tokens": 42}
                }
                """;

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        LlmRequest request = LlmRequest.of("test prompt");
        CompletableFuture<LlmResponse> future = client.completeAsync(request);
        LlmResponse response = future.get();

        assertEquals("Async result.", response.content());
        assertEquals(42, response.tokensUsed());
    }

    @Test
    @DisplayName("isAvailable returns true when API key is set and models endpoint responds")
    void isAvailable_returnsTrueWhenKeySet() {
        client = createClient("sk-test-key");

        server.expect(requestTo("https://api.openai.com/v1/models"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertTrue(client.isAvailable());
    }

    @Test
    @DisplayName("isAvailable returns false when API key is blank")
    void isAvailable_returnsFalseWhenKeyBlank() {
        client = createClient("");
        assertFalse(client.isAvailable());
    }

    @Test
    @DisplayName("isAvailable returns false when API key is null")
    void isAvailable_returnsFalseWhenKeyNull() {
        client = createClient(null);
        assertFalse(client.isAvailable());
    }

    @Test
    @DisplayName("isAvailable returns false when models endpoint fails")
    void isAvailable_returnsFalseWhenEndpointFails() {
        client = createClient("sk-test-key");

        server.expect(requestTo("https://api.openai.com/v1/models"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withServerError());

        assertFalse(client.isAvailable());
    }

    @Test
    @DisplayName("getProviderName returns openai")
    void getProviderName_returnsOpenAi() {
        client = createClient("sk-test-key");
        assertEquals("openai", client.getProviderName());
    }
}
