package ee.taltech.iti0302.backend.config;

import ee.taltech.iti0302.backend.exception.ApplicationException;
import ee.taltech.iti0302.backend.exception.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;

import java.time.Instant;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApplicationException.class)
    public ResponseEntity<ErrorResponse> handleApplication(ApplicationException ex) {
        ErrorResponse error = new ErrorResponse( 400, ex.getMessage(), Instant.now());
        return ResponseEntity.badRequest().body(error);
    }

    // Preserve status & message from places you throw ResponseStatusException
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException ex) {
        var status = ex.getStatusCode();
        var msg = ex.getReason() != null ? ex.getReason() : status.toString();
        log.warn("RSE {}: {}", status.value(), msg);
        return ResponseEntity.status(status).body(
                new ErrorResponse(status.value(), msg, Instant.now())
        );
    }

    // Common “bad request” cases
    @ExceptionHandler({
            IllegalArgumentException.class,
            MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class,
            ConstraintViolationException.class
    })
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex) {
        String msg =
                (ex instanceof MethodArgumentNotValidException manv && !manv.getBindingResult().getAllErrors().isEmpty())
                        ? manv.getBindingResult().getAllErrors().getFirst().getDefaultMessage()
                        : ex.getMessage();
        log.warn("400 Bad Request: {}", msg);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new ErrorResponse(400, msg != null ? msg : "Bad request", Instant.now())
        );
    }

    // 403 from Spring Security or your own checks
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        log.warn("403 Forbidden: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                new ErrorResponse(403, "Access is denied", Instant.now())
        );
    }

    // 409 scenarios
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleConflict(DataIntegrityViolationException ex) {
        log.warn("409 Conflict: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                new ErrorResponse(409, "Conflict: " + ex.getMostSpecificCause().getMessage(), Instant.now())
        );
    }

    // 415 wrong content-type
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMedia(HttpMediaTypeNotSupportedException ex) {
        log.warn("415 Unsupported Media Type: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(
                new ErrorResponse(415, ex.getMessage(), Instant.now())
        );
    }

    // Fallback: truly unexpected
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("500 Internal Server Error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                new ErrorResponse(500, "Internal server error", Instant.now())
        );
    }
}
