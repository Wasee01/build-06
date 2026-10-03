package com.validated.build_06.dto;

import com.validated.build_06.validation.ValidCrn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Enroll a student in a section")
public class EnrollmentRequest {

    @NotBlank(message = "studentId must not be blank")
    @Schema(example = "S-001")
    private String studentId;

    @NotBlank(message = "crn must not be blank")
    @ValidCrn
    @Schema(example = "12345")
    private String crn;

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getCrn() {
        return crn;
    }

    public void setCrn(String crn) {
        this.crn = crn;
    }
}