package com.validated.build_06.service;

import com.validated.build_06.dto.EnrollmentRequest;
import com.validated.build_06.exception.ConflictException;
import com.validated.build_06.model.Enrollment;
import com.validated.build_06.model.Section;
import com.validated.build_06.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.validated.build_06.dto.SwapRequest;
import com.validated.build_06.exception.BadRequestException;
import com.validated.build_06.exception.ResourceNotFoundException;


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


    @Transactional
    public Enrollment swap(SwapRequest req) {

        String studentId = req.getStudentId();
        String fromCrn = req.getFromSection();
        String toCrn = req.getToSection();

        // Rule 5: Source and target cannot be identical.
        if (fromCrn.equals(toCrn)) {
            throw new BadRequestException(
                    "swap.same-section",
                    "Source and target sections must be different.");
        }

        Section source;
        Section target;

        // Rule 1: Verify that both sections exist.
        // Acquire locks in consistent CRN order.
        if (fromCrn.compareTo(toCrn) < 0) {

            source = sectionService.getByCrnForUpdate(fromCrn);
            target = sectionService.getByCrnForUpdate(toCrn);

        } else {

            target = sectionService.getByCrnForUpdate(toCrn);
            source = sectionService.getByCrnForUpdate(fromCrn);
        }

        // Rule 2: Student must be enrolled in the source section.
        Enrollment enrollment = repo
                .findByStudentIdAndCrn(studentId, fromCrn)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "enrollment.not-found",
                        "Student is not enrolled in the source section."));

        // Rule 3: Student must not already hold the target enrollment.
        if (repo.existsByStudentIdAndCrn(studentId, toCrn)) {
            throw new ConflictException(
                    "enrollment.unique.student.crn",
                    "Student is already enrolled in the target section.");
        }

        // Rule 4: Target section must have an available seat.
        ensureSeatAvailable(target);



        // Release one seat from the source section.
        source.releaseSeat();

        // Reserve one seat in the target section.
        target.takeSeat();

        // Move the existing enrollment to the target section.
        enrollment.setCrn(toCrn);

        // Flush pending database changes within the transaction.
        return repo.saveAndFlush(enrollment);
    }

}
