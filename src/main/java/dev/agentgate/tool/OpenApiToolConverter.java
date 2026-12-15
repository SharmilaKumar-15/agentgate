package dev.agentgate.tool;

import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Converts an OpenAPI 3 document (JSON or YAML) into a list of {@link ToolDefinition}s:
 * one tool per operation (path + HTTP method).
 */
@Component
public class OpenApiToolConverter {

    public ParsedSpec convert(String specContent) {
        if (specContent == null || specContent.isBlank()) {
            throw new InvalidSpecException("Spec is empty");
        }

        ParseOptions options = new ParseOptions();
        options.setResolve(true);
        options.setResolveFully(true); // inline $refs so every tool schema is self-contained
        SwaggerParseResult result = new OpenAPIV3Parser().readContents(specContent, null, options);
        OpenAPI openApi = result.getOpenAPI();
        if (openApi == null || openApi.getPaths() == null) {
            String reason = result.getMessages() == null || result.getMessages().isEmpty()
                    ? "no paths found" : String.join("; ", result.getMessages());
            throw new InvalidSpecException("Not a valid OpenAPI 3 spec: " + reason);
        }

        List<ToolDefinition> tools = new ArrayList<>();
        openApi.getPaths().forEach((path, item) ->
                item.readOperationsMap().forEach((method, op) ->
                        tools.add(toTool(path, method, item, op))));

        String title = openApi.getInfo() != null && openApi.getInfo().getTitle() != null
                ? openApi.getInfo().getTitle() : "Untitled API";
        return new ParsedSpec(title, tools);
    }

    private ToolDefinition toTool(String path, PathItem.HttpMethod method, PathItem item, Operation op) {
        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();

        List<Parameter> params = new ArrayList<>();
        if (item.getParameters() != null) params.addAll(item.getParameters());
        if (op.getParameters() != null) params.addAll(op.getParameters());
        for (Parameter p : params) {
            Map<String, Object> schema = toMap(p.getSchema());
            if (p.getDescription() != null) schema.put("description", p.getDescription());
            properties.put(p.getName(), schema);
            if (Boolean.TRUE.equals(p.getRequired())) required.add(p.getName());
        }

        if (op.getRequestBody() != null && op.getRequestBody().getContent() != null) {
            MediaType json = op.getRequestBody().getContent().get("application/json");
            if (json != null && json.getSchema() != null) {
                properties.put("body", toMap(json.getSchema()));
                if (Boolean.TRUE.equals(op.getRequestBody().getRequired())) required.add("body");
            }
        }

        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", properties);
        if (!required.isEmpty()) parameters.put("required", required);

        return new ToolDefinition(
                toolName(path, method, op),
                description(path, method, op),
                parameters,
                new ToolDefinition.HttpBinding(method.name(), path));
    }

    /** LLM providers require tool names matching ^[a-zA-Z0-9_-]{1,64}$. */
    static String toolName(String path, PathItem.HttpMethod method, Operation op) {
        String raw = op.getOperationId() != null
                ? op.getOperationId()
                : method.name().toLowerCase(Locale.ROOT) + "_" + path;
        String cleaned = raw.replaceAll("[^a-zA-Z0-9_-]+", "_").replaceAll("_+", "_").replaceAll("^_|_$", "");
        return cleaned.length() > 64 ? cleaned.substring(0, 64) : cleaned;
    }

    private static String description(String path, PathItem.HttpMethod method, Operation op) {
        if (op.getSummary() != null && op.getDescription() != null) {
            return op.getSummary() + ". " + op.getDescription();
        }
        if (op.getSummary() != null) return op.getSummary();
        if (op.getDescription() != null) return op.getDescription();
        return method.name() + " " + path;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> toMap(Schema<?> schema) {
        if (schema == null) {
            return new LinkedHashMap<>(Map.of("type", "string"));
        }
        return new LinkedHashMap<>(Json.mapper().convertValue(schema, Map.class));
    }

    public record ParsedSpec(String title, List<ToolDefinition> tools) {
    }
}
