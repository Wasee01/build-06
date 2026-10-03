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
class EnrollmentConflictTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;

    @Test
    void duplicateEnrollment_returns409WithRuleName() throws Exception {
        // create a section
        String sectionJson = """
                {
                  "crn": "55555",
                  "courseCode": "CS101",
                  "termStart": "2030-01-15",
                  "termEnd": "2030-05-15"
                }
                """;
        mvc.perform(post("/api/sections")
                .contentType(MediaType.APPLICATION_JSON)
                .content(sectionJson))
                .andExpect(status().isCreated());

        String enrollJson = """
                { "studentId": "S-1", "crn": "55555" }
                """;

        // first enroll succeeds
        mvc.perform(post("/api/enrollments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(enrollJson))
                .andExpect(status().isCreated());

        // duplicate
        String response = mvc.perform(post("/api/enrollments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(enrollJson))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andReturn().getResponse().getContentAsString();

        JsonNode root = mapper.readTree(response);
        assertThat(root.get("status").asInt()).isEqualTo(409);
        assertThat(root.get("rule").asText()).isEqualTo("enrollment.unique.student.crn");
        assertThat(root.get("detail").asText()).contains("already enrolled");
    }
}