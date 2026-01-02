package com.banking.agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Simple Chat Service for OTel Agent version.
 * 
 * This version has NO built-in tracing - the OpenTelemetry Java Agent
 * provides instrumentation at runtime via bytecode injection.
 * 
 * The agent will capture:
 * - HTTP requests/responses
 * - Database queries
 * - Spring MVC controller calls
 * 
 * But it will NOT capture:
 * - LLM-specific context (prompts, completions, tokens)
 * - Spring AI semantic spans
 * - Custom business context
 */
@Service
public class SimpleChatService {
    
    private final ChatClient.Builder chatClientBuilder;
    
    public SimpleChatService(ChatClient.Builder chatClientBuilder) {
        this.chatClientBuilder = chatClientBuilder;
    }
    
    /**
     * Send a chat message to the LLM provider.
     * No custom tracing - OTel Agent handles HTTP-level instrumentation.
     */
    public String chat(String prompt, String provider) {
        ChatClient chatClient = chatClientBuilder.build();
        
        String response = chatClient.prompt()
                .user(prompt)
                .call()
                .content();
        
        return response != null ? response : "No response from LLM";
    }
}
