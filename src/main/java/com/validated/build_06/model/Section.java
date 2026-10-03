package com.validated.build_06.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "sections")
public class Section {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String crn;

    @Column(nullable = false)
    private String courseCode;

    @Column(nullable = false)
    private LocalDate termStart;

    @Column(nullable = false)
    private LocalDate termEnd;

    public Section() {
    }

    public Section(String crn, String courseCode, LocalDate termStart, LocalDate termEnd) {
        this.crn = crn;
        this.courseCode = courseCode;
        this.termStart = termStart;
        this.termEnd = termEnd;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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