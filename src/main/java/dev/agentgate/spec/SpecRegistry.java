package dev.agentgate.spec;

import dev.agentgate.tool.OpenApiToolConverter;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stage 1: specs live in this JVM's memory.
 *
 * This is deliberate. It works with one instance, and breaks as soon as you run two
 * behind a load balancer (a spec registered on instance A is a 404 on instance B).
 * Fixing that is Stage 2 (stateless service + shared store). See README.
 */
@Service
public class SpecRegistry {

    private final ConcurrentHashMap<String, RegisteredSpec> specs = new ConcurrentHashMap<>();
    private final OpenApiToolConverter converter;

    public SpecRegistry(OpenApiToolConverter converter) {
        this.converter = converter;
    }

    public RegisteredSpec register(String specContent) {
        OpenApiToolConverter.ParsedSpec parsed = converter.convert(specContent);
        RegisteredSpec spec = new RegisteredSpec(
                UUID.randomUUID().toString(), parsed.title(), Instant.now(), parsed.tools());
        specs.put(spec.id(), spec);
        return spec;
    }

    public Optional<RegisteredSpec> find(String id) {
        return Optional.ofNullable(specs.get(id));
    }

    public Collection<RegisteredSpec> all() {
        return specs.values();
    }

    public boolean delete(String id) {
        return specs.remove(id) != null;
    }
}
