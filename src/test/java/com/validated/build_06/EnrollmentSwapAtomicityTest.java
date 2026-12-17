
package com.validated.build_06;

import com.validated.build_06.repository.EnrollmentRepository;
import com.validated.build_06.repository.SectionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:swap-atomicity;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class EnrollmentSwapAtomicityTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EnrollmentRepository enrollments;

    @Autowired
    private SectionRepository sections;

    @Test
    void swapIntoFullSection_preservesOriginalEnrollment() throws Exception {

        // Arrange: create the source and target sections.
        createSection("12345", 5);
        createSection("67890", 1);

        // Enroll S-001 in the source section.
        enrollStudent("S-001", "12345");

        // Fill the target section with another student.
        enrollStudent("S-002", "67890");

        // Capture the seat counts before attempting the swap.
        int sourceBefore = sections.findByCrn("12345")
                .orElseThrow()
                .getSeatsTaken();

        int targetBefore = sections.findByCrn("67890")
                .orElseThrow()
                .getSeatsTaken();

        assertThat(sourceBefore).isEqualTo(1);
        assertThat(targetBefore).isEqualTo(1);

        // Act: attempt to swap into the full target section.
        mvc.perform(post("/api/enrollments/swap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "studentId": "S-001",
                                    "fromSection": "12345",
                                    "toSection": "67890"
                                }
                                """))
                .andExpect(status().isConflict());

    // Assert 1: Student remains enrolled in the source section.
        assertThat(enrollments.existsByStudentIdAndCrn("S-001", "12345"))
                .isTrue();

    // Assert 2: Student is not enrolled in the target section.
        assertThat(enrollments.existsByStudentIdAndCrn("S-001", "67890"))
                .isFalse();

    // Assert 3: Source section's occupied seat count is unchanged.
        assertThat(sections.findByCrn("12345")
                .orElseThrow()
                .getSeatsTaken())
                .isEqualTo(sourceBefore);

    // Assert 4: Target section's occupied seat count is unchanged.
        assertThat(sections.findByCrn("67890")
                .orElseThrow()
                .getSeatsTaken())
                .isEqualTo(targetBefore);
    }

    private void createSection(String crn, int capacity)
            throws Exception {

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

    private void enrollStudent(String studentId, String crn)
            throws Exception {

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
