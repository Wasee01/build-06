package com.validated.build_06.service;

import com.validated.build_06.dto.EnrollmentRequest;
import com.validated.build_06.exception.ConflictException;
import com.validated.build_06.model.Enrollment;
import com.validated.build_06.model.Section;
import com.validated.build_06.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnrollmentService {

    private final EnrollmentRepository repo;
    private final SectionService sectionService;

    public EnrollmentService(EnrollmentRepository repo, SectionService sectionService) {
        this.repo = repo;
        this.sectionService = sectionService;
    }

    @Transactional
    public Enrollment enroll(EnrollmentRequest req) {
        // Lock before reading capacity or checking for duplicate registrations.
        Section section = sectionService.getByCrnForUpdate(req.getCrn());

        if (repo.existsByStudentIdAndCrn(req.getStudentId(), req.getCrn())) {
            throw new ConflictException("enrollment.unique.student.crn",
                    "Student '" + req.getStudentId() + "' is already enrolled in CRN "
                            + req.getCrn() + ".");
        }
        ensureSeatAvailable(section);
        section.takeSeat();
        // Both the enrollment and the managed Section update commit or roll back together.
        return repo.save(new Enrollment(req.getStudentId(), req.getCrn()));
    }

    private void ensureSeatAvailable(Section section) {
        if (!section.hasSeat()) {
            throw new ConflictException("section.capacity.full",
                    "Section with CRN " + section.getCrn() + " is full.");
        }
    }
}
