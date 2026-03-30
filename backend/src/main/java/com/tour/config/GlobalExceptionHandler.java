package com.tour.config;

import com.tour.exception.RateLimitException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e) {
    String message = e.getBindingResult()
        .getFieldErrors()
        .stream()
        .map(this::formatFieldError)
        .collect(Collectors.joining("; "));
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorBody(message.isBlank() ? "请求参数不合法" : message));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<Map<String, Object>> handleDataIntegrity(DataIntegrityViolationException e) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorBody("数据格式错误或字段约束不满足"));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException e) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorBody(e.getMessage() == null ? "请求参数错误" : e.getMessage()));
  }

  @ExceptionHandler(RateLimitException.class)
  public ResponseEntity<Map<String, Object>> handleRateLimit(RateLimitException e) {
    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
        .body(errorBody(e.getMessage() == null ? "请求过于频繁，请稍后再试" : e.getMessage()));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> handleGeneric(Exception e) {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorBody("服务内部错误，请稍后重试"));
  }

  private String formatFieldError(FieldError fieldError) {
    return fieldError.getField() + ": " + (fieldError.getDefaultMessage() == null ? "字段不合法" : fieldError.getDefaultMessage());
  }

  private Map<String, Object> errorBody(String message) {
    Map<String, Object> map = new HashMap<>();
    map.put("message", message);
    return map;
  }
}
