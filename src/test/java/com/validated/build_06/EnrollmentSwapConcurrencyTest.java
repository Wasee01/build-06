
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

import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:swap-concurrency;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class EnrollmentSwapConcurrencyTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EnrollmentRepository enrollments;

    @Autowired
    private SectionRepository sections;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void concurrentSwapsForLastSeat_exactlyOneSucceeds()
            throws Exception {

        // Arrange: Create two source sections and one target.
        createSection("12345", 5);
        createSection("23456", 5);
        createSection("67890", 2);

        // Enroll the two competing students.
        enrollStudent("S-001", "12345");
        enrollStudent("S-002", "23456");

        // Occupy one of the two target seats.
        enrollStudent("S-003", "67890");

        // Confirm that exactly one target seat remains.
        Section targetBefore = sections.findByCrn("67890")
                .orElseThrow();

        assertThat(targetBefore.getCapacity()).isEqualTo(2);
        assertThat(targetBefore.getSeatsTaken()).isEqualTo(1);

        // Create two worker threads.
        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        // Ensure both threads are ready before starting.
        CountDownLatch ready = new CountDownLatch(2);

        // Release both requests together.
        CountDownLatch start = new CountDownLatch(1);

        try {

            Future<MvcResult> first = executor.submit(() ->
                    performConcurrentSwap(
                            "S-001", "12345", "67890",
                            ready, start));

            Future<MvcResult> second = executor.submit(() ->
                    performConcurrentSwap(
                            "S-002", "23456", "67890",
                            ready, start));

            // Wait until both threads are ready.
            assertThat(ready.await(10, TimeUnit.SECONDS))
                    .isTrue();

            // Start both swap requests.
            start.countDown();

            // Wait for both requests to finish.
            MvcResult resultA = first.get(
                    20, TimeUnit.SECONDS);

            MvcResult resultB = second.get(
                    20, TimeUnit.SECONDS);

            int statusA = resultA.getResponse().getStatus();
            int statusB = resultB.getResponse().getStatus();

            // Exactly one succeeds and one is rejected.
            assertThat(new int[]{statusA, statusB})
                    .containsExactlyInAnyOrder(200, 409);

            // Verify the rejected request's specific error.
            MvcResult rejected =
                    statusA == 409 ? resultA : resultB;

            var problem = mapper.readTree(
                    rejected.getResponse().getContentAsString());

            assertThat(problem.get("rule").asText())
                    .isEqualTo("section.capacity.full");

            // Determine which student won.
            String winner =
                    statusA == 200 ? "S-001" : "S-002";

            String loser =
                    statusA == 200 ? "S-002" : "S-001";

            String winnerSource =
                    statusA == 200 ? "12345" : "23456";

            String loserSource =
                    statusA == 200 ? "23456" : "12345";

            // Winner moved to the target section.
            assertThat(enrollments.existsByStudentIdAndCrn(
                    winner, "67890")).isTrue();

            assertThat(enrollments.existsByStudentIdAndCrn(
                    winner, winnerSource)).isFalse();

            // Loser remains enrolled in their original section.
            assertThat(enrollments.existsByStudentIdAndCrn(
                    loser, loserSource)).isTrue();

            assertThat(enrollments.existsByStudentIdAndCrn(
                    loser, "67890")).isFalse();

            // Verify source section seat counts.
            assertThat(sections.findByCrn(winnerSource)
                    .orElseThrow().getSeatsTaken())
                    .isEqualTo(0);

            assertThat(sections.findByCrn(loserSource)
                    .orElseThrow().getSeatsTaken())
                    .isEqualTo(1);

            // Target occupancy must equal capacity.
            Section targetAfter = sections.findByCrn("67890")
                    .orElseThrow();

            assertThat(targetAfter.getSeatsTaken())
                    .isEqualTo(targetAfter.getCapacity());

            assertThat(targetAfter.getSeatsTaken())
                    .isEqualTo(2);

            // Prove actual enrollment records also match capacity.
            assertThat(enrollments.countByCrn("67890"))
                    .isEqualTo(2);

            // Existing student must remain enrolled.
            assertThat(enrollments.existsByStudentIdAndCrn(
                    "S-003", "67890")).isTrue();

        } finally {

            // Release waiting threads if a test assertion fails.
            start.countDown();

            // Always shut down the thread pool.
            executor.shutdownNow();
        }
    }

    private MvcResult performConcurrentSwap(
            String studentId,
            String fromCrn,
            String toCrn,
            CountDownLatch ready,
            CountDownLatch start) throws Exception {

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException(
                    "Concurrent start signal timed out.");
        }

        String body = """
                {
                    "studentId": "%s",
                    "fromSection": "%s",
                    "toSection": "%s"
                }
                """.formatted(studentId, fromCrn, toCrn);

        return mvc.perform(post("/api/enrollments/swap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    private void createSection(
            String crn, int capacity) throws Exception {

        String body = """
                {
                    "crn": "%s",
                    "courseCode": "CS101",
                    "termStart": "2030-01-15",
                    "termEnd": "2030-05-15",
                    "capacity": %d
                }
                """.formatted(crn, capacity);

        mvc.perform(post("/api/sections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private void enrollStudent(
            String studentId, String crn) throws Exception {

        String body = """
                {
                    "studentId": "%s",
                    "crn": "%s"
                }
                """.formatted(studentId, crn);

        mvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }
}
