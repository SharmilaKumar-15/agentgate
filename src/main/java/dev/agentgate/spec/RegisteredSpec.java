package dev.agentgate.spec;

import dev.agentgate.tool.ToolDefinition;

import java.time.Instant;
import java.util.List;

public record RegisteredSpec(String id, String title, Instant registeredAt, List<ToolDefinition> tools) {
}
