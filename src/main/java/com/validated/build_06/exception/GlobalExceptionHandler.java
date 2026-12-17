package com.validated.build_06.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex,
                        HttpServletRequest req) {
                ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                                HttpStatus.BAD_REQUEST, "Validation failed for one or more fields.");
                pd.setTitle("Validation Failed");
                pd.setType(URI.create("https://example.com/problems/validation"));
                pd.setInstance(URI.create(req.getRequestURI()));

                List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                                .map(this::toFieldError)
                                .toList();
                // also include global (object-level) errors
                List<Map<String, String>> globalErrors = ex.getBindingResult().getGlobalErrors().stream()
                                .map(ge -> Map.of("field", ge.getObjectName(), "message", ge.getDefaultMessage()))
                                .toList();

                pd.setProperty("errors", errors);
                if (!globalErrors.isEmpty()) {
                        pd.setProperty("globalErrors", globalErrors);
                }
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                                .body(pd);
        }

        private Map<String, String> toFieldError(FieldError fe) {
                return Map.of(
                                "field", fe.getField(),
                                "message", fe.getDefaultMessage() == null ? "invalid" : fe.getDefaultMessage(),
                                "rejectedValue", String.valueOf(fe.getRejectedValue()));
        }

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ProblemDetail> handleNotFound(
                ResourceNotFoundException ex,
                HttpServletRequest req) {

                ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                        HttpStatus.NOT_FOUND, ex.getMessage());

                pd.setTitle("Resource Not Found");
                pd.setType(URI.create("https://example.com/problems/not-found"));
                pd.setInstance(URI.create(req.getRequestURI()));

                // Machine-readable error identifier.
                pd.setProperty("rule", ex.getRule());

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                        .body(pd);
        }

        @ExceptionHandler(ConflictException.class)
        public ResponseEntity<ProblemDetail> handleConflict(ConflictException ex,
                        HttpServletRequest req) {
                ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
                pd.setTitle("Conflict");
                pd.setType(URI.create("https://example.com/problems/conflict"));
                pd.setInstance(URI.create(req.getRequestURI()));
                pd.setProperty("rule", ex.getRule());
                return ResponseEntity.status(HttpStatus.CONFLICT)
                                .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                                .body(pd);
        }

        @ExceptionHandler({ HttpMessageNotReadableException.class,
                        MethodArgumentTypeMismatchException.class,
                        IllegalArgumentException.class })
        public ResponseEntity<ProblemDetail> handleBadRequest(Exception ex, HttpServletRequest req) {
                ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                                HttpStatus.BAD_REQUEST, "Malformed request.");
                pd.setTitle("Bad Request");
                pd.setType(URI.create("https://example.com/problems/bad-request"));
                pd.setInstance(URI.create(req.getRequestURI()));
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                                .body(pd);
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ProblemDetail> handleAll(Exception ex, HttpServletRequest req) {
                // Never leak internals.
                ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                                HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
                pd.setTitle("Internal Server Error");
                pd.setType(URI.create("https://example.com/problems/internal"));
                pd.setInstance(URI.create(req.getRequestURI()));
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                                .body(pd);
        }

        @ExceptionHandler(BadRequestException.class)
        public ResponseEntity<ProblemDetail> handleBusinessBadRequest(
                BadRequestException ex,
                HttpServletRequest req) {

                ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                        HttpStatus.BAD_REQUEST, ex.getMessage());

                pd.setTitle("Bad Request");
                pd.setType(URI.create("https://example.com/problems/bad-request"));
                pd.setInstance(URI.create(req.getRequestURI()));

                pd.setProperty("rule", ex.getRule());

                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                        .body(pd);
        }
}