
package com.validated.build_06.dto;

import com.validated.build_06.validation.ValidCrn;
import jakarta.validation.constraints.NotBlank;

public class SwapRequest {

    @NotBlank(message = "studentId must not be blank")
    private String studentId;

    @NotBlank(message = "fromSection must not be blank")
    @ValidCrn
    private String fromSection;

    @NotBlank(message = "toSection must not be blank")
    @ValidCrn
    private String toSection;

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getFromSection() {
        return fromSection;
    }

    public void setFromSection(String fromSection) {
        this.fromSection = fromSection;
    }

    public String getToSection() {
        return toSection;
    }

    public void setToSection(String toSection) {
        this.toSection = toSection;
    }
}
