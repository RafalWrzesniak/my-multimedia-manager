package wrzesniak.rafal.my.multimedia.manager.controller;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import wrzesniak.rafal.my.multimedia.manager.domain.error.BasicApplicationException;
import wrzesniak.rafal.my.multimedia.manager.domain.error.ConcurrentUpdateException;
import wrzesniak.rafal.my.multimedia.manager.domain.error.InvalidTokenException;
import wrzesniak.rafal.my.multimedia.manager.domain.error.ProductNotFoundException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@ControllerAdvice
public class ExceptionHandlerAdvice {

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(ConstraintViolationException e) {
        List<String> messages = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessageTemplate)
                .toList();

        return buildResponseEntity(messages);
    }

    @ExceptionHandler(BasicApplicationException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(BasicApplicationException e) {
        return buildResponseEntity(List.of(e.getClass().getSimpleName()));
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleProductNotFound(ProductNotFoundException e) {
        return buildResponseEntity(HttpStatus.NOT_FOUND, List.of(e.getClass().getSimpleName()));
    }

    @ExceptionHandler(ConcurrentUpdateException.class)
    public ResponseEntity<Map<String, Object>> handleConcurrentUpdate(ConcurrentUpdateException e) {
        return buildResponseEntity(HttpStatus.CONFLICT, List.of(e.getClass().getSimpleName()));
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidToken(InvalidTokenException e) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(Map.of(
                        "status", HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                        "code", HttpStatus.UNAUTHORIZED.value(),
                        "timestamp", LocalDateTime.now()));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(BindException e) {
        List<String> errors = e.getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .toList();

        return buildResponseEntity(errors);
    }

    private ResponseEntity<Map<String, Object>> buildResponseEntity(List<String> messages) {
        return buildResponseEntity(HttpStatus.BAD_REQUEST, messages);
    }

    private ResponseEntity<Map<String, Object>> buildResponseEntity(HttpStatus status, List<String> messages) {
        return ResponseEntity
                .status(status)
                .body(Map.of(
                        "status", status.getReasonPhrase(),
                        "code", status.value(),
                        "messages", messages,
                        "timestamp", LocalDateTime.now()));
    }
}
