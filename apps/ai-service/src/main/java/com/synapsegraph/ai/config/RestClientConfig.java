package com.synapsegraph.ai.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    private static final Duration BACKEND_CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration BACKEND_READ_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration OLLAMA_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration CLOUD_CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    @Bean(name = "backendRestClient")
    RestClient backendRestClient(
            @Value("${ai.backend.api-url:http://localhost:8080/api/v1}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) BACKEND_CONNECT_TIMEOUT.toMillis());
        factory.setReadTimeout((int) BACKEND_READ_TIMEOUT.toMillis());
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    @Bean(name = "ollamaRestClient")
    RestClient ollamaRestClient(
            @Value("${ai.ollama.base-url:http://ollama:11434}") String baseUrl,
            @Value("${ai.ollama.timeout:30s}") Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) OLLAMA_CONNECT_TIMEOUT.toMillis());
        factory.setReadTimeout((int) readTimeout.toMillis());
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    @Bean(name = "openaiRestClient")
    RestClient openaiRestClient(
            @Value("${ai.openai.base-url:https://api.openai.com}") String baseUrl,
            @Value("${ai.openai.api-key:}") String apiKey,
            @Value("${ai.openai.timeout:60s}") Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) CLOUD_CONNECT_TIMEOUT.toMillis());
        factory.setReadTimeout((int) readTimeout.toMillis());
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory);
        if (apiKey != null && !apiKey.isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + apiKey);
        }
        return builder.build();
    }

    @Bean(name = "anthropicRestClient")
    RestClient anthropicRestClient(
            @Value("${ai.anthropic.base-url:https://api.anthropic.com}") String baseUrl,
            @Value("${ai.anthropic.api-key:}") String apiKey,
            @Value("${ai.anthropic.timeout:60s}") Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) CLOUD_CONNECT_TIMEOUT.toMillis());
        factory.setReadTimeout((int) readTimeout.toMillis());
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory);
        builder.defaultHeader("anthropic-version", ANTHROPIC_VERSION);
        if (apiKey != null && !apiKey.isBlank()) {
            builder.defaultHeader("x-api-key", apiKey);
        }
        return builder.build();
    }
}
