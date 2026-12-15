package dev.agentgate.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SpecControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void registerThenListTools() throws Exception {
        String spec;
        try (var in = getClass().getResourceAsStream("/bookstore.yaml")) {
            spec = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }

        String response = mvc.perform(post("/api/specs").contentType("application/yaml").content(spec))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Bookstore API"))
                .andReturn().getResponse().getContentAsString();
        String id = json.readTree(response).get("id").asText();

        mvc.perform(get("/api/specs/{id}/tools", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void invalidSpecIs400() throws Exception {
        mvc.perform(post("/api/specs").contentType("text/plain").content("not a spec"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid OpenAPI spec"));
    }

    @Test
    void unknownSpecIs404() throws Exception {
        mvc.perform(get("/api/specs/{id}/tools", "nope")).andExpect(status().isNotFound());
    }
}
