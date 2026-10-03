package com.validated.build_06.service;

import com.validated.build_06.dto.EnrollmentRequest;
import com.validated.build_06.exception.ConflictException;
import com.validated.build_06.model.Enrollment;
import com.validated.build_06.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;

@Service
public class EnrollmentService {

    private final EnrollmentRepository repo;
    private final SectionService sectionService;

    public EnrollmentService(EnrollmentRepository repo, SectionService sectionService) {
        this.repo = repo;
        this.sectionService = sectionService;
    }

    public Enrollment enroll(EnrollmentRequest req) {
        // make sure the section exists first (404 if not)
        sectionService.getByCrn(req.getCrn());

        if (repo.existsByStudentIdAndCrn(req.getStudentId(), req.getCrn())) {
            throw new ConflictException("enrollment.unique.student.crn",
                    "Student '" + req.getStudentId() + "' is already enrolled in CRN "
                            + req.getCrn() + ".");
        }
        return repo.save(new Enrollment(req.getStudentId(), req.getCrn()));
    }
}