package com.validated.build_06.controller;

import com.validated.build_06.dto.CourseRequest;
import com.validated.build_06.model.Course;
import com.validated.build_06.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping(path = "/api/courses")
@Tag(name = "Courses", description = "Course CRUD")
public class CourseController {

    private final CourseService service;

    public CourseController(CourseService service) {
        this.service = service;
    }

    @Operation(summary = "List courses (paged, sorted)")
    @GetMapping
    public Page<Course> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "code,asc") String sort) {

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100), // enforce maximum 100
                parseSort(sort));
        return service.list(pageable);
    }

    @Operation(summary = "Get a course by id")
    @GetMapping("/{id}")
    public Course get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Create a course")
    @PostMapping
    public ResponseEntity<Course> create(@Valid @RequestBody CourseRequest req) {
        Course created = service.create(req);
        return ResponseEntity.created(URI.create("/api/courses/" + created.getId())).body(created);
    }

    @Operation(summary = "Update a course")
    @PutMapping("/{id}")
    public Course update(@PathVariable Long id, @Valid @RequestBody CourseRequest req) {
        return service.update(id, req);
    }

    @Operation(summary = "Delete a course")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    static Sort parseSort(String sort) {
        if (sort == null || sort.isBlank())
            return Sort.by(Sort.Direction.ASC, "code");
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        Sort.Direction dir = (parts.length > 1 && parts[1].equalsIgnoreCase("desc"))
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return Sort.by(dir, field);
    }
}