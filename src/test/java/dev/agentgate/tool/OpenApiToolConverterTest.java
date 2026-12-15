package dev.agentgate.tool;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenApiToolConverterTest {

    private final OpenApiToolConverter converter = new OpenApiToolConverter();

    private static String bookstore() throws IOException {
        try (var in = OpenApiToolConverterTest.class.getResourceAsStream("/bookstore.yaml")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void createsOneToolPerOperation() throws IOException {
        var parsed = converter.convert(bookstore());

        assertThat(parsed.title()).isEqualTo("Bookstore API");
        assertThat(parsed.tools()).extracting(ToolDefinition::name)
                .containsExactlyInAnyOrder("searchBooks", "addBook", "get_books_bookId");
    }

    @Test
    @SuppressWarnings("unchecked")
    void mapsQueryParamsAndRequiredFlags() throws IOException {
        ToolDefinition search = tool("searchBooks");

        assertThat(search.description()).isEqualTo("Search books. Find books by author or title keyword.");
        assertThat(search.http()).isEqualTo(new ToolDefinition.HttpBinding("GET", "/books"));
        Map<String, Object> props = (Map<String, Object>) search.parameters().get("properties");
        assertThat(props).containsKeys("q", "limit");
        assertThat((Map<String, Object>) props.get("q")).containsEntry("description", "Search keyword");
        assertThat((List<String>) search.parameters().get("required")).containsExactly("q");
    }

    @Test
    @SuppressWarnings("unchecked")
    void inlinesRequestBodyRefs() throws IOException {
        ToolDefinition add = tool("addBook");

        Map<String, Object> props = (Map<String, Object>) add.parameters().get("properties");
        Map<String, Object> body = (Map<String, Object>) props.get("body");
        assertThat(body).doesNotContainKey("$ref");
        assertThat((Map<String, Object>) body.get("properties")).containsKeys("title", "author", "price");
        assertThat((List<String>) add.parameters().get("required")).containsExactly("body");
    }

    @Test
    void rejectsGarbage() {
        assertThatThrownBy(() -> converter.convert("hello")).isInstanceOf(InvalidSpecException.class);
        assertThatThrownBy(() -> converter.convert("  ")).isInstanceOf(InvalidSpecException.class);
    }

    private ToolDefinition tool(String name) throws IOException {
        return converter.convert(bookstore()).tools().stream()
                .filter(t -> t.name().equals(name)).findFirst().orElseThrow();
    }
}
