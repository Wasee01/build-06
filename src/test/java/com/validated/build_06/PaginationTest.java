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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PaginationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;

    @Test
    void oversizedSize_isCappedAt100() throws Exception {
        // seed 25 courses; request size=10000
        for (int i = 0; i < 25; i++) {
            String body = String.format(
                    "{\"code\":\"C%03d\",\"title\":\"T%d\",\"credits\":3}", i, i);
            mvc.perform(post("/api/courses")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
                    .andExpect(status().isCreated());
        }

        String response = mvc.perform(get("/api/courses")
                .param("page", "0")
                .param("size", "10000")
                .param("sort", "code,asc"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = mapper.readTree(response);
        assertThat(root.get("size").asInt()).isEqualTo(100);
        assertThat(root.get("number").asInt()).isEqualTo(0);
        assertThat(root.get("content").size()).isLessThanOrEqualTo(100);
    }

    @Test
    void defaultSize_is20() throws Exception {
        String response = mvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = mapper.readTree(response);
        assertThat(root.get("size").asInt()).isEqualTo(20);
    }

    @Test
    void sortDescendingIsHonored() throws Exception {
        for (int i = 0; i < 5; i++) {
            String body = String.format(
                    "{\"code\":\"Z%03d\",\"title\":\"T%d\",\"credits\":3}", i, i);
            mvc.perform(post("/api/courses")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
                    .andExpect(status().isCreated());
        }
        String response = mvc.perform(get("/api/courses")
                .param("sort", "code,desc"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode content = mapper.readTree(response).get("content");
        String first = content.get(0).get("code").asText();
        String last = content.get(content.size() - 1).get("code").asText();
        assertThat(first.compareTo(last)).isGreaterThan(0);
    }
}