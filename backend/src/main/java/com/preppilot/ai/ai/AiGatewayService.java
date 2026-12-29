package com.preppilot.ai.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Centralized gateway for OpenAI calls via Spring AI.
 * Keeps provider configuration and API keys strictly on the backend.
 */
@Service
public class AiGatewayService {

    private static final String PLACEHOLDER_KEY = "not-configured";

    private final ChatClient chatClient;
    private final String apiKey;

    public AiGatewayService(
            ChatClient.Builder chatClientBuilder,
            @Value("${spring.ai.openai.api-key:not-configured}") String apiKey
    ) {
        this.chatClient = chatClientBuilder.build();
        this.apiKey = apiKey;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank() && !PLACEHOLDER_KEY.equals(apiKey);
    }

    public String prompt(String systemInstruction, String userPrompt) {
        if (!isConfigured()) {
            throw new IllegalStateException("OpenAI API key is not configured on the backend");
        }
        return chatClient.prompt()
                .system(systemInstruction)
                .user(userPrompt)
                .call()
                .content();
    }
}
