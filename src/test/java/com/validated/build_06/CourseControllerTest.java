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
class CourseControllerTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void invalidCourseRequest_returnsProblemDetailWithEveryField() throws Exception {
        String body = """
                { "code": "", "title": "", "credits": -1 }
                """;

        String response = mvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andReturn().getResponse().getContentAsString();

        JsonNode root = mapper.readTree(response);
        assertThat(root.get("status").asInt()).isEqualTo(400);
        assertThat(root.get("title").asText()).isEqualTo("Validation Failed");

        JsonNode errors = root.get("errors");
        assertThat(errors.isArray()).isTrue();
        assertThat(errors).hasSize(4);

        var fields = new java.util.HashSet<String>();
        errors.forEach(e -> fields.add(e.get("field").asText()));
        assertThat(fields).containsExactlyInAnyOrder("code", "title", "credits");
    }

    @Test
    void missingCourse_returns404ProblemDetail() throws Exception {
        String response = mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .get("/api/courses/9999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andReturn().getResponse().getContentAsString();

        JsonNode root = mapper.readTree(response);
        assertThat(root.get("status").asInt()).isEqualTo(404);
        assertThat(root.get("title").asText()).isEqualTo("Resource Not Found");
        assertThat(root.get("detail").asText()).contains("9999");
    }
}