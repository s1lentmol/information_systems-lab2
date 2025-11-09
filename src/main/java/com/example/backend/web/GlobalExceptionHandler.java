package com.example.backend.web;

import jakarta.persistence.PersistenceException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.OffsetDateTime;
import java.util.*;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<String> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(this::formatFieldError)
            .toList();
        
        log.warn("Validation errors on {}: {}", request.getRequestURI(), errors);
        
        return ResponseEntity.badRequest().body(createErrorResponse(
            HttpStatus.BAD_REQUEST,
            "Ошибка валидации",
            String.join("; ", errors),
            request.getRequestURI(),
            Map.of("errors", errors)
        ));
    }

    private String formatFieldError(FieldError error) {
        String field = error.getField();
        String message = error.getDefaultMessage();
        
        return switch (field) {
            case "name" -> message != null && message.contains("255") 
                ? "Имя не должно превышать 255 символов"
                : message != null && message.contains("blank")
                ? "Имя обязательно для заполнения"
                : "Некорректное значение поля 'Имя': " + message;
            case "height" -> "Рост должен быть не менее 1";
            case "nationality" -> "Национальность обязательна для заполнения";
            case "eyeColor" -> "Цвет глаз обязателен для заполнения";
            case "hairColor" -> "Цвет волос обязателен для заполнения";
            case "coordinates" -> "Координаты обязательны для заполнения";
            default -> message != null ? message : "Ошибка валидации поля: " + field;
        };
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<Map<String, Object>> handleBadRequest(
            Exception ex, HttpServletRequest request) {
        log.warn("Bad request on {}: {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.badRequest().body(createErrorResponse(
            HttpStatus.BAD_REQUEST,
            "Некорректный запрос",
            ex.getMessage(),
            request.getRequestURI()
        ));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(
            NoSuchElementException ex, HttpServletRequest request) {
        log.warn("Not found on {}: {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(createErrorResponse(
            HttpStatus.NOT_FOUND,
            "Не найдено",
            "Запрашиваемый объект не найден",
            request.getRequestURI()
        ));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, Object>> handleDataAccess(
            DataAccessException ex, HttpServletRequest request) {
        log.warn("Data access error on {}: {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(createErrorResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Ошибка базы данных",
            "Не удалось выполнить операцию с базой данных",
            request.getRequestURI()
        ));
    }

    @ExceptionHandler({CannotCreateTransactionException.class, TransactionSystemException.class, 
            PersistenceException.class})
    public ResponseEntity<Map<String, Object>> handlePersistence(
            Exception ex, HttpServletRequest request) {
        log.warn("Persistence layer unavailable on {}", request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(createErrorResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Ошибка базы данных",
            "Не удалось подключиться к базе данных",
            request.getRequestURI()
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(
            Exception ex, HttpServletRequest request) {
        String errorId = UUID.randomUUID().toString();
        log.error("Unexpected error [{}] on {}", errorId, request.getRequestURI(), ex);
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(createErrorResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Внутренняя ошибка сервера",
            "Произошла непредвиденная ошибка. Попробуйте позже.",
            request.getRequestURI(),
            Map.of("errorId", errorId)
        ));
    }

    private Map<String, Object> createErrorResponse(HttpStatus status, String error, 
            String message, String path) {
        return createErrorResponse(status, error, message, path, Collections.emptyMap());
    }

    private Map<String, Object> createErrorResponse(HttpStatus status, String error, 
            String message, String path, Map<String, Object> extra) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", OffsetDateTime.now());
        body.put("status", status.value());
        body.put("error", error);
        body.put("message", message);
        body.put("path", path);
        body.putAll(extra);
        return body;
    }
}
