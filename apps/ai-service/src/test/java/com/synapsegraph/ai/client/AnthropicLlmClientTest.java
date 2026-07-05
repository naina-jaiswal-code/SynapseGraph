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

class AnthropicLlmClientTest {

    private MockRestServiceServer server;
    private RestClient restClient;
    private AnthropicLlmClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.anthropic.com");
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
    }

    private AnthropicLlmClient createClient(String apiKey) {
        return new AnthropicLlmClient(restClient, "claude-sonnet-4-20250514", apiKey);
    }

    @Test
    @DisplayName("complete returns content and tokens from Anthropic response")
    void complete_returnsContentAndTokens() {
        client = createClient("sk-ant-test-key");
        String responseBody = """
                {
                  "id": "msg_001",
                  "type": "message",
                  "role": "assistant",
                  "content": [
                    {
                      "type": "text",
                      "text": "This developer has excellent skills."
                    }
                  ],
                  "model": "claude-sonnet-4-20250514",
                  "stop_reason": "end_turn",
                  "usage": {
                    "input_tokens": 80,
                    "output_tokens": 40
                  }
                }
                """;

        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        LlmRequest request = LlmRequest.of("Explain match", "You are an expert advisor.");
        LlmResponse response = client.complete(request);

        assertEquals("This developer has excellent skills.", response.content());
        assertEquals("anthropic", response.provider());
        assertEquals(120, response.tokensUsed());
        assertTrue(response.durationMs() >= 0);
        server.verify();
    }

    @Test
    @DisplayName("complete returns empty response when Anthropic returns null body")
    void complete_returnsEmptyOnNullResponse() {
        client = createClient("sk-ant-test-key");

        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());

        LlmRequest request = LlmRequest.of("test prompt");
        LlmResponse response = client.complete(request);

        assertTrue(response.isEmpty());
        assertEquals("anthropic", response.provider());
    }

    @Test
    @DisplayName("complete handles response with no content blocks")
    void complete_handlesNoContentBlocks() {
        client = createClient("sk-ant-test-key");
        String responseBody = """
                {
                  "id": "msg_002",
                  "type": "message",
                  "role": "assistant",
                  "content": [],
                  "usage": {
                    "input_tokens": 10,
                    "output_tokens": 0
                  }
                }
                """;

        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        LlmRequest request = LlmRequest.of("test prompt");
        LlmResponse response = client.complete(request);

        assertTrue(response.isEmpty());
    }

    @Test
    @DisplayName("complete handles response with no usage field")
    void complete_handlesNoUsage() {
        client = createClient("sk-ant-test-key");
        String responseBody = """
                {
                  "id": "msg_003",
                  "type": "message",
                  "role": "assistant",
                  "content": [
                    {
                      "type": "text",
                      "text": "Good match."
                    }
                  ]
                }
                """;

        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        LlmRequest request = LlmRequest.of("test prompt");
        LlmResponse response = client.complete(request);

        assertEquals("Good match.", response.content());
        assertEquals(0, response.tokensUsed());
    }

    @Test
    @DisplayName("complete concatenates multiple text content blocks")
    void complete_concatenatesMultipleTextBlocks() {
        client = createClient("sk-ant-test-key");
        String responseBody = """
                {
                  "id": "msg_004",
                  "type": "message",
                  "role": "assistant",
                  "content": [
                    {
                      "type": "text",
                      "text": "Part 1. "
                    },
                    {
                      "type": "text",
                      "text": "Part 2."
                    }
                  ],
                  "usage": {
                    "input_tokens": 50,
                    "output_tokens": 20
                  }
                }
                """;

        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        LlmRequest request = LlmRequest.of("test prompt");
        LlmResponse response = client.complete(request);

        assertEquals("Part 1. Part 2.", response.content());
        assertEquals(70, response.tokensUsed());
    }

    @Test
    @DisplayName("completeAsync returns same result as complete")
    void completeAsync_returnsResult() throws Exception {
        client = createClient("sk-ant-test-key");
        String responseBody = """
                {
                  "id": "msg_005",
                  "type": "message",
                  "role": "assistant",
                  "content": [
                    {
                      "type": "text",
                      "text": "Async result."
                    }
                  ],
                  "usage": {
                    "input_tokens": 30,
                    "output_tokens": 12
                  }
                }
                """;

        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        LlmRequest request = LlmRequest.of("test prompt");
        CompletableFuture<LlmResponse> future = client.completeAsync(request);
        LlmResponse response = future.get();

        assertEquals("Async result.", response.content());
        assertEquals(42, response.tokensUsed());
    }

    @Test
    @DisplayName("isAvailable returns true when API key is set")
    void isAvailable_returnsTrueWhenKeySet() {
        client = createClient("sk-ant-test-key");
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
    @DisplayName("getProviderName returns anthropic")
    void getProviderName_returnsAnthropic() {
        client = createClient("sk-ant-test-key");
        assertEquals("anthropic", client.getProviderName());
    }
}
