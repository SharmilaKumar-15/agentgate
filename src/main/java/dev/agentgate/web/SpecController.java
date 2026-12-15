package dev.agentgate.web;

import dev.agentgate.spec.RegisteredSpec;
import dev.agentgate.spec.SpecRegistry;
import dev.agentgate.tool.ToolDefinition;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/specs")
public class SpecController {

    private final SpecRegistry registry;

    public SpecController(SpecRegistry registry) {
        this.registry = registry;
    }

    /** Body: the raw OpenAPI 3 document, JSON or YAML. */
    @PostMapping(consumes = {"application/json", "application/yaml", "application/x-yaml", "text/plain"})
    public ResponseEntity<RegisteredSpec> register(@RequestBody String specContent) {
        RegisteredSpec spec = registry.register(specContent);
        return ResponseEntity.created(URI.create("/api/specs/" + spec.id())).body(spec);
    }

    @GetMapping
    public List<SpecSummary> list() {
        return registry.all().stream()
                .map(s -> new SpecSummary(s.id(), s.title(), s.tools().size()))
                .toList();
    }

    @GetMapping("/{id}")
    public RegisteredSpec get(@PathVariable String id) {
        return registry.find(id).orElseThrow(() -> notFound(id));
    }

    @GetMapping("/{id}/tools")
    public List<ToolDefinition> tools(@PathVariable String id) {
        return get(id).tools();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        if (!registry.delete(id)) throw notFound(id);
        return ResponseEntity.noContent().build();
    }

    private static ResponseStatusException notFound(String id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No spec with id " + id);
    }

    public record SpecSummary(String id, String title, int toolCount) {
    }
}
