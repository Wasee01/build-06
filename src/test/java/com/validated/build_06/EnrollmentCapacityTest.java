package com.validated.build_06;

import com.validated.build_06.model.Section;
import com.validated.build_06.repository.EnrollmentRepository;
import com.validated.build_06.repository.SectionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:capacity-tests;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class EnrollmentCapacityTest {

    @Autowired MockMvc mvc;
    @Autowired SectionRepository sections;
    @Autowired EnrollmentRepository enrollments;

    @Test
    void sectionCapacity_isExposedAndDefaultsForExistingClients() throws Exception {
        mvc.perform(post("/api/sections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sectionJson("81001", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.capacity").value(Section.DEFAULT_CAPACITY))
                .andExpect(jsonPath("$.seatsTaken").value(0));

        createSection("81002", 2);
        assertSeatCount("81002", 0);

        mvc.perform(post("/api/sections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sectionJson("81003", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void enrollment_reservesSeatAndRejectsDuplicateAndFullSection() throws Exception {
        createSection("82001", 1);

        mvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON)
                        .content(enrollmentJson("S-001", "82001")))
                .andExpect(status().isCreated());
        assertThat(enrollments.existsByStudentIdAndCrn("S-001", "82001")).isTrue();
        assertSeatCount("82001", 1);

        mvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON)
                        .content(enrollmentJson("S-001", "82001")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.rule").value("enrollment.unique.student.crn"));

        mvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON)
                        .content(enrollmentJson("S-002", "82001")))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.rule").value("section.capacity.full"));

        assertThat(enrollments.existsByStudentIdAndCrn("S-002", "82001")).isFalse();
        assertThat(enrollments.existsByStudentIdAndCrn("S-001", "82001")).isTrue();
        assertSeatCount("82001", 1);
    }

    @Test
    void sectionUpdate_cannotReduceCapacityBelowOccupiedSeatsOrOrphanEnrollments() throws Exception {
        createSection("83001", 2);
        mvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON)
                        .content(enrollmentJson("S-001", "83001")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON)
                        .content(enrollmentJson("S-002", "83001")))
                .andExpect(status().isCreated());
        Long id = sections.findByCrn("83001").orElseThrow().getId();

        mvc.perform(put("/api/sections/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(sectionJson("83001", 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.rule").value("section.capacity.below-occupied"));

        mvc.perform(put("/api/sections/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(sectionJson("83002", 2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.rule").value("section.crn.occupied"));

        mvc.perform(delete("/api/sections/{id}", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.rule").value("section.delete.occupied"));

        assertThat(sections.findByCrn("83001").orElseThrow().getCapacity()).isEqualTo(2);
        assertSeatCount("83001", 2);
    }

    @Test
    void concurrentEnrollmentsForOneSeat_exactlyOneSucceeds() throws Exception {
        createSection("84001", 1);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> enrollConcurrently("S-001", "84001", ready, start));
            var second = executor.submit(() -> enrollConcurrently("S-002", "84001", ready, start));
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            MvcResult a = first.get(20, TimeUnit.SECONDS);
            MvcResult b = second.get(20, TimeUnit.SECONDS);
            assertThat(new int[]{a.getResponse().getStatus(), b.getResponse().getStatus()})
                    .containsExactlyInAnyOrder(201, 409);
            MvcResult rejected = a.getResponse().getStatus() == 409 ? a : b;
            assertThat(rejected.getResponse().getContentAsString())
                    .contains("section.capacity.full");

            assertSeatCount("84001", 1);
            assertThat(sections.findByCrn("84001").orElseThrow().getCapacity()).isEqualTo(1);
            assertThat(enrollments.existsByStudentIdAndCrn("S-001", "84001")
                    ^ enrollments.existsByStudentIdAndCrn("S-002", "84001")).isTrue();
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private MvcResult enrollConcurrently(String student, String crn,
                                         CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Start signal timed out");
        }
        return mvc.perform(post("/api/enrollments").contentType(MediaType.APPLICATION_JSON)
                        .content(enrollmentJson(student, crn)))
                .andReturn();
    }

    private void createSection(String crn, int capacity) throws Exception {
        mvc.perform(post("/api/sections").contentType(MediaType.APPLICATION_JSON)
                        .content(sectionJson(crn, capacity)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.capacity").value(capacity))
                .andExpect(jsonPath("$.seatsTaken").value(0));
    }

    private void assertSeatCount(String crn, int expected) {
        assertThat(sections.findByCrn(crn).orElseThrow().getSeatsTaken()).isEqualTo(expected);
        assertThat(enrollments.countByCrn(crn)).isEqualTo(expected);
    }

    private static String sectionJson(String crn, Integer capacity) {
        String json = """
                {"crn":"%s", "courseCode":"CS101", "termStart":"2030-01-15", "termEnd":"2030-05-15"}
                """.formatted(crn).strip();
        return capacity == null ? json
                : json.substring(0, json.length() - 1) + ",\"capacity\":" + capacity + "}";
    }

    private static String enrollmentJson(String student, String crn) {
        return """
                {"studentId":"%s", "crn":"%s"}
                """.formatted(student, crn);
    }
}
