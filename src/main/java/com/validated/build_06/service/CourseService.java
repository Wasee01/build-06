package com.validated.build_06.service;

import com.validated.build_06.dto.CourseRequest;
import com.validated.build_06.exception.ConflictException;
import com.validated.build_06.exception.ResourceNotFoundException;
import com.validated.build_06.model.Course;
import com.validated.build_06.repository.CourseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class CourseService {

    private final CourseRepository repo;

    public CourseService(CourseRepository repo) {
        this.repo = repo;
    }

    public Page<Course> list(Pageable pageable) {
        return repo.findAll(pageable);
    }

    public Course get(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course " + id + " not found"));
    }

    public Course create(CourseRequest req) {
        if (repo.existsByCode(req.getCode())) {
            throw new ConflictException("course.code.unique",
                    "A course with code '" + req.getCode() + "' already exists.");
        }
        return repo.save(new Course(req.getCode(), req.getTitle(), req.getCredits()));
    }

    public Course update(Long id, CourseRequest req) {
        Course existing = get(id);
        if (!existing.getCode().equals(req.getCode()) && repo.existsByCode(req.getCode())) {
            throw new ConflictException("course.code.unique",
                    "A course with code '" + req.getCode() + "' already exists.");
        }
        existing.setCode(req.getCode());
        existing.setTitle(req.getTitle());
        existing.setCredits(req.getCredits());
        return repo.save(existing);
    }

    public void delete(Long id) {
        if (!repo.existsById(id)) {
            throw new ResourceNotFoundException("Course " + id + " not found");
        }
        repo.deleteById(id);
    }
}