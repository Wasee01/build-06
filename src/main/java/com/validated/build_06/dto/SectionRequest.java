package com.validated.build_06.dto;

import com.validated.build_06.validation.ValidCrn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

@Schema(description = "Create or update a section")
public class SectionRequest {

    @NotBlank(message = "crn must not be blank")
    @ValidCrn
    @Schema(example = "12345")
    private String crn;

    @NotBlank(message = "courseCode must not be blank")
    @Schema(example = "CS101")
    private String courseCode;

    @NotNull(message = "termStart must not be null")
    @Future(message = "termStart must be in the future")
    @Schema(example = "2030-01-15")
    private LocalDate termStart;

    @NotNull(message = "termEnd must not be null")
    @Future(message = "termEnd must be in the future")
    @Schema(example = "2030-05-15")
    private LocalDate termEnd;

    // Optional for backward compatibility with existing section requests.
    @Min(value = 1, message = "capacity must be at least 1")
    @Schema(example = "30")
    private Integer capacity;

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public String getCrn() {
        return crn;
    }

    public void setCrn(String crn) {
        this.crn = crn;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public LocalDate getTermStart() {
        return termStart;
    }

    public void setTermStart(LocalDate termStart) {
        this.termStart = termStart;
    }

    public LocalDate getTermEnd() {
        return termEnd;
    }

    public void setTermEnd(LocalDate termEnd) {
        this.termEnd = termEnd;
    }
}
