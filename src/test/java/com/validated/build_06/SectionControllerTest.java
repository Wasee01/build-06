package com.validated.build_06;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SectionControllerTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;

    @Test
    void invalidCrn_usesCustomConstraintMessage() throws Exception {
        String body = """
                {
                  "crn": "ABC",
                  "courseCode": "CS101",
                  "termStart": "2030-01-15",
                  "termEnd": "2030-05-15"
                }
                """;

        String response = mvc.perform(post("/api/sections")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = mapper.readTree(response);
        JsonNode errors = root.get("errors");
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0).get("field").asText()).isEqualTo("crn");
        assertThat(errors.get(0).get("message").asText()).contains("5 digits");
    }

    @Test
    void pastTermStart_isRejectedByFuture() throws Exception {
        String body = """
                {
                  "crn": "12345",
                  "courseCode": "CS101",
                  "termStart": "2000-01-15",
                  "termEnd": "2000-05-15"
                }
                """;

        String response = mvc.perform(post("/api/sections")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        JsonNode errors = mapper.readTree(response).get("errors");
        var fields = new java.util.HashSet<String>();
        errors.forEach(e -> fields.add(e.get("field").asText()));
        assertThat(fields).contains("termStart", "termEnd");
    }
}