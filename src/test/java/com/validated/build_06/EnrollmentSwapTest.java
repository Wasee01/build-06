
package com.validated.build_06;

import com.validated.build_06.repository.EnrollmentRepository;
import com.validated.build_06.repository.SectionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:swap-tests;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class EnrollmentSwapTest {

    private static final String STUDENT = "S-001";
    private static final String SOURCE = "12345";
    private static final String TARGET = "67890";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EnrollmentRepository enrollments;

    @Autowired
    private SectionRepository sections;

    @BeforeEach
    void setUp() throws Exception {

        // Reset database records before each test.
        enrollments.deleteAll();
        sections.deleteAll();

        createSection(SOURCE, 5);
        createSection(TARGET, 1);
    }

    // SUCCESS: Verify all four required postconditions.
    @Test
    void successfulSwap_returns200AndUpdatesBothSections()
            throws Exception {

        enrollStudent(STUDENT, SOURCE);

        int sourceBefore = occupiedSeats(SOURCE);
        int targetBefore = occupiedSeats(TARGET);

        swap(STUDENT, SOURCE, TARGET)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(STUDENT))
                .andExpect(jsonPath("$.crn").value(TARGET));

        // Postcondition 1: Student enrolled in target.
        assertThat(enrollments.existsByStudentIdAndCrn(
                STUDENT, TARGET)).isTrue();

        // Postcondition 2: Student no longer enrolled in source.
        assertThat(enrollments.existsByStudentIdAndCrn(
                STUDENT, SOURCE)).isFalse();

        // Postcondition 3: Source seat count decreased by one.
        assertThat(occupiedSeats(SOURCE))
                .isEqualTo(sourceBefore - 1);

        // Postcondition 4: Target seat count increased by one.
        assertThat(occupiedSeats(TARGET))
                .isEqualTo(targetBefore + 1);
    }

    // ERROR 1A: Source section does not exist.
    @Test
    void missingSourceSection_returns404() throws Exception {

        assertProblem(
                swap(STUDENT, "99999", TARGET),
                404,
                "section.not-found");
    }

    // ERROR 1B: Target section does not exist.
    @Test
    void missingTargetSection_returns404() throws Exception {

        enrollStudent(STUDENT, SOURCE);

        assertProblem(
                swap(STUDENT, SOURCE, "99999"),
                404,
                "section.not-found");

        assertThat(enrollments.existsByStudentIdAndCrn(
                STUDENT, SOURCE)).isTrue();
    }

    // ERROR 2: Student is not enrolled in the source section.
    @Test
    void missingSourceEnrollment_returns404() throws Exception {

        assertProblem(
                swap(STUDENT, SOURCE, TARGET),
                404,
                "enrollment.not-found");
    }

    // ERROR 3: Student is already enrolled in the target section.
    @Test
    void duplicateTargetEnrollment_returns409() throws Exception {

        enrollStudent(STUDENT, SOURCE);
        enrollStudent(STUDENT, TARGET);

        assertProblem(
                swap(STUDENT, SOURCE, TARGET),
                409,
                "enrollment.unique.student.crn");

        assertThat(occupiedSeats(SOURCE)).isEqualTo(1);
        assertThat(occupiedSeats(TARGET)).isEqualTo(1);
    }

    // ERROR 4: Target section is full.
    @Test
    void fullTargetSection_returns409AndPreservesOriginalState()
            throws Exception {

        enrollStudent(STUDENT, SOURCE);
        enrollStudent("S-002", TARGET);

        int sourceBefore = occupiedSeats(SOURCE);
        int targetBefore = occupiedSeats(TARGET);

        assertProblem(
                swap(STUDENT, SOURCE, TARGET),
                409,
                "section.capacity.full");

        assertThat(enrollments.existsByStudentIdAndCrn(
                STUDENT, SOURCE)).isTrue();

        assertThat(enrollments.existsByStudentIdAndCrn(
                STUDENT, TARGET)).isFalse();

        assertThat(occupiedSeats(SOURCE))
                .isEqualTo(sourceBefore);

        assertThat(occupiedSeats(TARGET))
                .isEqualTo(targetBefore);
    }

    // ERROR 5: Source and target are identical.
    @Test
    void sameSection_returns400() throws Exception {

        enrollStudent(STUDENT, SOURCE);

        assertProblem(
                swap(STUDENT, SOURCE, SOURCE),
                400,
                "swap.same-section");

        assertThat(enrollments.existsByStudentIdAndCrn(
                STUDENT, SOURCE)).isTrue();

        assertThat(occupiedSeats(SOURCE)).isEqualTo(1);
    }

    // VALIDATION: All three request fields are required.
    @Test
    void missingRequiredFields_returns400() throws Exception {

        mvc.perform(post("/api/enrollments/swap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        "application/problem+json"))
                .andExpect(jsonPath("$.errors.length()").value(3));
    }

    // VALIDATION: CRN must contain exactly five digits.
    @Test
    void invalidCrn_returns400() throws Exception {

        swap(STUDENT, "ABC", TARGET)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    // ---------------- Helper methods ----------------

    private ResultActions swap(
            String studentId,
            String fromCrn,
            String toCrn) throws Exception {

        String body = """
                {
                    "studentId": "%s",
                    "fromSection": "%s",
                    "toSection": "%s"
                }
                """.formatted(studentId, fromCrn, toCrn);

        return mvc.perform(post("/api/enrollments/swap")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private void assertProblem(
            ResultActions result,
            int expectedStatus,
            String expectedRule) throws Exception {

        result.andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(
                        "application/problem+json"))
                .andExpect(jsonPath("$.status")
                        .value(expectedStatus))
                .andExpect(jsonPath("$.rule")
                        .value(expectedRule));
    }

    private int occupiedSeats(String crn) {

        return sections.findByCrn(crn)
                .orElseThrow()
                .getSeatsTaken();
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
