# AgentGate

An open-source gateway that turns any REST API into tools an LLM agent can call.
Upload an OpenAPI spec, get back tool definitions in the JSON-schema format that OpenAI, Anthropic and Gemini function calling accept.

This project is built in stages. Each stage hits a real scaling problem and fixes it, and the notes below record that story.

## Stage 1: one instance, in-memory (current)

**What it does**

- `POST /api/specs` registers an OpenAPI 3 spec (JSON or YAML) and returns the generated tools
- `GET /api/specs`, `GET /api/specs/{id}`, `GET /api/specs/{id}/tools`, `DELETE /api/specs/{id}`

**Try it**

```bash
mvn spring-boot:run
```

```bash
curl -X POST localhost:8080/api/specs -H 'Content-Type: application/yaml' --data-binary @examples/bookstore.yaml
```

```bash
curl localhost:8080/api/specs/<id>/tools
```

**Known limitation (on purpose):** specs are stored in a `ConcurrentHashMap` inside the JVM. With one instance this is fine. Run two behind a load balancer and a spec registered on instance A returns 404 from instance B. Stage 2 fixes this.

## Roadmap

| Stage | Goal | Concept |
|---|---|---|
| 1 | OpenAPI to tools | Stateless services |
| 2 | Two instances behind Nginx (Docker Compose) | Load balancing |
| 3 | Redis cache for specs and LLM responses | Caching |
| 4 | PostgreSQL storage, indexes | Databases |
| 5 | Read replica for the usage dashboard | Replication |
| 6 | RabbitMQ for slow tool calls, retries, DLQ, idempotency keys | Message queues |
| 7 | Per-user rate limits and credits in Redis | Rate limiting |
| 8 | Multi-provider LLM router with fallback | Reliability |
| 9 | k6 load test, results in this README | Capacity |

## Development

Requires JDK 21 and Maven.

```bash
mvn test
```
