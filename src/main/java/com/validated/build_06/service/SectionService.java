package com.validated.build_06.service;

import com.validated.build_06.dto.SectionRequest;
import com.validated.build_06.exception.ConflictException;
import com.validated.build_06.exception.ResourceNotFoundException;
import com.validated.build_06.model.Section;
import com.validated.build_06.repository.SectionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SectionService {

    private final SectionRepository repo;

    public SectionService(SectionRepository repo) {
        this.repo = repo;
    }

    public Page<Section> list(Pageable pageable) {
        return repo.findAll(pageable);
    }

    public Section get(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Section " + id + " not found"));
    }

    public Section create(SectionRequest req) {
        if (repo.existsByCrn(req.getCrn())) {
            throw new ConflictException("section.crn.unique",
                    "A section with CRN '" + req.getCrn() + "' already exists.");
        }
        int capacity = req.getCapacity() == null ? Section.DEFAULT_CAPACITY : req.getCapacity();
        return repo.save(new Section(req.getCrn(), req.getCourseCode(),
                req.getTermStart(), req.getTermEnd(), capacity));
    }

    @Transactional
    public Section update(Long id, SectionRequest req) {
        Section existing = getByIdForUpdate(id);
        if (!existing.getCrn().equals(req.getCrn()) && existing.getSeatsTaken() > 0) {
            throw new ConflictException("section.crn.occupied",
                    "Cannot change the CRN of a section with occupied seats.");
        }
        if (req.getCapacity() != null) {
            if (req.getCapacity() < existing.getSeatsTaken()) {
                throw new ConflictException("section.capacity.below-occupied",
                        "Capacity cannot be reduced below the number of occupied seats.");
            }
            existing.setCapacity(req.getCapacity());
        }
        if (!existing.getCrn().equals(req.getCrn()) && repo.existsByCrn(req.getCrn())) {
            throw new ConflictException("section.crn.unique",
                    "A section with CRN '" + req.getCrn() + "' already exists.");
        }
        existing.setCrn(req.getCrn());
        existing.setCourseCode(req.getCourseCode());
        existing.setTermStart(req.getTermStart());
        existing.setTermEnd(req.getTermEnd());
        return repo.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Section existing = getByIdForUpdate(id);
        if (existing.getSeatsTaken() > 0) {
            throw new ConflictException("section.delete.occupied",
                    "Cannot delete a section with occupied seats.");
        }
        repo.delete(existing);
    }

    private Section getByIdForUpdate(Long id) {
        return repo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Section " + id + " not found"));
    }

    public Section getByCrn(String crn) {

        return repo.findByCrn(crn)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "section.not-found",
                                "Section with CRN " + crn + " not found"));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Section getByCrnForUpdate(String crn) {

        return repo.findByCrnForUpdate(crn)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "section.not-found",
                                "Section with CRN " + crn + " not found"));
    }
}
