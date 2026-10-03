package com.validated.build_06.service;

import com.validated.build_06.dto.SectionRequest;
import com.validated.build_06.exception.ConflictException;
import com.validated.build_06.exception.ResourceNotFoundException;
import com.validated.build_06.model.Section;
import com.validated.build_06.repository.SectionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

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
        return repo.save(new Section(req.getCrn(), req.getCourseCode(),
                req.getTermStart(), req.getTermEnd()));
    }

    public Section update(Long id, SectionRequest req) {
        Section existing = get(id);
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

    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("Section " + id + " not found");
        }
        repo.deleteById(id);

    }

    public Section getByCrn(String crn) {
        return repo.findAll().stream()
                .filter(s -> s.getCrn().equals(crn))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Section with CRN " + crn + " not found"));
    }

}