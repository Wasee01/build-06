package com.validated.build_06.repository;

import com.validated.build_06.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    boolean existsByStudentIdAndCrn(String studentId, String crn);

    Optional<Enrollment> findByStudentIdAndCrn(String studentId, String crn);

    long countByCrn(String crn);
}
