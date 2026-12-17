package com.validated.build_06.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import java.time.LocalDate;

@Entity
@Table(name = "sections")
@Check(constraints = "capacity > 0 and seats_taken >= 0 and seats_taken <= capacity")
public class Section {
    public static final int DEFAULT_CAPACITY = 30;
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

    @Column(nullable = false)
    private int capacity = DEFAULT_CAPACITY;

    @Column(name = "seats_taken", nullable = false)
    private int seatsTaken;

    public Section() {
    }

    public Section(String crn, String courseCode, LocalDate termStart, LocalDate termEnd) {
        this(crn, courseCode, termStart, termEnd, DEFAULT_CAPACITY);
    }

    public Section(String crn, String courseCode, LocalDate termStart, LocalDate termEnd, int capacity) {
        this.crn = crn;
        this.courseCode = courseCode;
        this.termStart = termStart;
        this.termEnd = termEnd;
        setCapacity(capacity);
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        if (capacity < 1 || capacity < seatsTaken) {
            throw new IllegalArgumentException("Capacity must be positive and cannot be below occupied seats");
        }
        this.capacity = capacity;
    }

    public int getSeatsTaken() {
        return seatsTaken;
    }

    public boolean hasSeat() {
        return seatsTaken < capacity;
    }

    public void takeSeat() {
        if (!hasSeat()) {
            throw new IllegalStateException("Section is full");
        }
        seatsTaken++;
    }

    public void releaseSeat() {
        if (seatsTaken == 0) {
            throw new IllegalStateException("Section has no occupied seats");
        }
        seatsTaken--;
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
