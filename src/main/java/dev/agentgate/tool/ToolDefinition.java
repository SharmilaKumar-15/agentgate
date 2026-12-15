package dev.agentgate.tool;

import java.util.Map;

/**
 * One tool an LLM can call, in the JSON-schema shape that OpenAI, Anthropic and Gemini
 * function calling all accept: a name, a description and a parameters schema.
 * {@code http} records how AgentGate will turn the call back into a real HTTP request.
 */
public record ToolDefinition(
        String name,
        String description,
        Map<String, Object> parameters,
        HttpBinding http) {

    public record HttpBinding(String method, String path) {
    }
}
