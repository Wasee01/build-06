package com.validated.build_06.controller;

import com.validated.build_06.dto.SectionRequest;
import com.validated.build_06.model.Section;
import com.validated.build_06.service.SectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping(path = "/api/sections")
@Tag(name = "Sections", description = "Section CRUD")
public class SectionController {

    private final SectionService service;

    public SectionController(SectionService service) {
        this.service = service;
    }

    @Operation(summary = "List sections (paged, sorted)")
    @GetMapping
    public Page<Section> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "crn,asc") String sort) {

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                CourseController.parseSort(sort));
        return service.list(pageable);
    }

    @Operation(summary = "Get a section by id")
    @GetMapping("/{id}")
    public Section get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Create a section")
    @PostMapping
    public ResponseEntity<Section> create(@Valid @RequestBody SectionRequest req) {
        Section created = service.create(req);
        return ResponseEntity.created(URI.create("/api/sections/" + created.getId())).body(created);
    }

    @Operation(summary = "Update a section")
    @PutMapping("/{id}")
    public Section update(@PathVariable Long id, @Valid @RequestBody SectionRequest req) {
        return service.update(id, req);
    }

    @Operation(summary = "Delete a section")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}