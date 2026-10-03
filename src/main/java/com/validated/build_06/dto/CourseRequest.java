package com.validated.build_06.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

@Schema(description = "Create or update a course")
public class CourseRequest {

    @NotBlank(message = "code must not be blank")
    @Size(min = 2, max = 12, message = "code must be between 2 and 12 characters")
    @Schema(example = "CS101")
    private String code;

    @NotBlank(message = "title must not be blank")
    @Size(max = 120, message = "title must be at most 120 characters")
    @Schema(example = "Intro to Computer Science")
    private String title;

    @Positive(message = "credits must be positive")
    @Max(value = 12, message = "credits must be at most 12")
    @Schema(example = "3")
    private int credits;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }
}