package com.validated.build_06.controller;

import com.validated.build_06.dto.EnrollmentRequest;
import com.validated.build_06.model.Enrollment;
import com.validated.build_06.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.validated.build_06.dto.SwapRequest;

import java.net.URI;

@RestController
@RequestMapping(path = "/api/enrollments")
@Tag(name = "Enrollments", description = "Student enrollment")
public class EnrollmentController {

    private final EnrollmentService service;

    public EnrollmentController(EnrollmentService service) {
        this.service = service;
    }

    @Operation(summary = "Enroll a student in a section")
    @PostMapping
    public ResponseEntity<Enrollment> enroll(@Valid @RequestBody EnrollmentRequest req) {
        Enrollment e = service.enroll(req);
        return ResponseEntity.created(URI.create("/api/enrollments/" + e.getId())).body(e);
    }

    @PostMapping("/swap")
    public ResponseEntity<Enrollment> swap(
            @Valid @RequestBody SwapRequest req) {

        return ResponseEntity.ok(service.swap(req));
    }
}