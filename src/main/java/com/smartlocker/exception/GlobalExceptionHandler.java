package com.smartlocker.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.time.Instant;
import java.util.List;

/**
 * Centralised exception handler that maps domain and validation exceptions
 * to RFC 9457 Problem Details responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // -------------------------------------------------------------------------
    // 404 Not Found
    // -------------------------------------------------------------------------

    @ExceptionHandler(LockerNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleLockerNotFound(
            LockerNotFoundException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.NOT_FOUND, "Locker Not Found", ex.getMessage(), request);
    }

    @ExceptionHandler(SlotNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleSlotNotFound(
            SlotNotFoundException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.NOT_FOUND, "Slot Not Found", ex.getMessage(), request);
    }

    @ExceptionHandler(PackageNotFoundException.class)
    public ResponseEntity<ProblemDetail> handlePackageNotFound(
            PackageNotFoundException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.NOT_FOUND, "Package Not Found", ex.getMessage(), request);
    }

    // -------------------------------------------------------------------------
    // 409 Conflict
    // -------------------------------------------------------------------------

    @ExceptionHandler(DuplicateLockerNameException.class)
    public ResponseEntity<ProblemDetail> handleDuplicateLockerName(
            DuplicateLockerNameException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.CONFLICT, "Duplicate Locker Name", ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateTrackingNumberException.class)
    public ResponseEntity<ProblemDetail> handleDuplicateTrackingNumber(
            DuplicateTrackingNumberException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.CONFLICT, "Duplicate Tracking Number", ex.getMessage(), request);
    }

    // -------------------------------------------------------------------------
    // 422 Unprocessable Entity
    // -------------------------------------------------------------------------

    @ExceptionHandler(NoAvailableSlotException.class)
    public ResponseEntity<ProblemDetail> handleNoAvailableSlot(
            NoAvailableSlotException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.UNPROCESSABLE_ENTITY, "No Available Slot", ex.getMessage(), request);
    }

    @ExceptionHandler(InvalidSlotStateException.class)
    public ResponseEntity<ProblemDetail> handleInvalidSlotState(
            InvalidSlotStateException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Slot State", ex.getMessage(), request);
    }

    // -------------------------------------------------------------------------
    // 400 Bad Request
    // -------------------------------------------------------------------------

    @ExceptionHandler(InvalidPickupCodeException.class)
    public ResponseEntity<ProblemDetail> handleInvalidPickupCode(
            InvalidPickupCodeException ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.BAD_REQUEST, "Invalid Pickup Code", ex.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidationErrors(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        List<String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .sorted()
                .toList();

        ProblemDetail problem = newProblem(HttpStatus.BAD_REQUEST, "Validation Failed",
                "One or more fields have invalid values", request);
        problem.setProperty("errors", fieldErrors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {

        List<String> violations = ex.getConstraintViolations().stream()
                .map(cv -> cv.getPropertyPath() + ": " + cv.getMessage())
                .sorted()
                .toList();

        ProblemDetail problem = newProblem(HttpStatus.BAD_REQUEST, "Constraint Violation",
                "One or more path or query parameters are invalid", request);
        problem.setProperty("errors", violations);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request) {

        String detail = "Parameter '%s' has invalid value '%s'".formatted(ex.getName(), ex.getValue());
        return buildProblem(HttpStatus.BAD_REQUEST, "Invalid Parameter", detail, request);
    }

    // -------------------------------------------------------------------------
    // Fallback
    // -------------------------------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleGenericException(
            Exception ex, HttpServletRequest request) {
        return buildProblem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "An unexpected error occurred", request);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private ResponseEntity<ProblemDetail> buildProblem(
            HttpStatus status, String title, String detail, HttpServletRequest request) {
        return ResponseEntity.status(status).body(newProblem(status, title, detail, request));
    }

    private ProblemDetail newProblem(
            HttpStatus status, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}
