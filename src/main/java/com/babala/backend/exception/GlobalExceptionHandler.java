package com.babala.backend.exception;
import com.babala.backend.dto.common.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
 private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
 @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
 public ResponseEntity<ApiErrorResponse> handleStatus(org.springframework.web.server.ResponseStatusException ex,HttpServletRequest req) {
  return build(HttpStatus.valueOf(ex.getStatusCode().value()),ex.getReason(),req,Map.of());
 }
 @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
 public ResponseEntity<ApiErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest req) {
  return build(HttpStatus.BAD_REQUEST, "Invalid request body or parameter type", req, Map.of());
 }
 @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class, org.springframework.dao.PessimisticLockingFailureException.class})
 public ResponseEntity<ApiErrorResponse> handleConflict(Exception ex, HttpServletRequest req) {
  return build(HttpStatus.CONFLICT, "Data conflicts with existing records or was updated concurrently", req, Map.of());
 }
 @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
 public ResponseEntity<ApiErrorResponse> handleAuthentication(Exception ex,HttpServletRequest req) {
  return build(HttpStatus.UNAUTHORIZED,"Invalid login credentials",req,Map.of());
 }
 @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
 public ResponseEntity<ApiErrorResponse> handleForbidden(Exception ex,HttpServletRequest req) {
  return build(HttpStatus.FORBIDDEN,"Access denied",req,Map.of());
 }
 @ExceptionHandler(ConflictException.class)
 public ResponseEntity<ApiErrorResponse> handleConflict(ConflictException ex,HttpServletRequest req) {
  return build(HttpStatus.CONFLICT,ex.getMessage(),req,Map.of());
 }
 @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
 public ResponseEntity<ApiErrorResponse> handleMissingRoute(Exception ex,HttpServletRequest req) {
  return build(HttpStatus.NOT_FOUND,"Endpoint not found",req,Map.of());
 }
 @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
 public ResponseEntity<ApiErrorResponse> handleMethod(Exception ex,HttpServletRequest req) {
  return build(HttpStatus.METHOD_NOT_ALLOWED,"HTTP method is not supported for this endpoint",req,Map.of());
 }
 @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
 public ResponseEntity<ApiErrorResponse> handleMediaType(Exception ex,HttpServletRequest req) {
  return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"Use application/json for this request",req,Map.of());
 }
 @ExceptionHandler(org.springframework.web.bind.MissingServletRequestParameterException.class)
 public ResponseEntity<ApiErrorResponse> handleMissingParameter(Exception ex,HttpServletRequest req) {
  return build(HttpStatus.BAD_REQUEST,"Required request parameter is missing",req,Map.of());
 }
 @ExceptionHandler(ResourceNotFoundException.class)
 public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest req) {
  return build(HttpStatus.NOT_FOUND, ex.getMessage(), req, Map.of());
 }
 @ExceptionHandler(BusinessRuleException.class)
 public ResponseEntity<ApiErrorResponse> handleBusiness(BusinessRuleException ex, HttpServletRequest req) {
  return build(HttpStatus.BAD_REQUEST, ex.getMessage(), req, Map.of());
 }
 @ExceptionHandler(MethodArgumentNotValidException.class)
 public ResponseEntity<ApiErrorResponse> handleBodyValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
  Map<String,String> errors = new LinkedHashMap<>();
  ex.getBindingResult().getFieldErrors().forEach(e -> errors.putIfAbsent(e.getField(), e.getDefaultMessage()));
  return build(HttpStatus.BAD_REQUEST, "Request validation failed", req, errors);
 }
 @ExceptionHandler(ConstraintViolationException.class)
 public ResponseEntity<ApiErrorResponse> handleConstraint(ConstraintViolationException ex, HttpServletRequest req) {
  return build(HttpStatus.BAD_REQUEST, ex.getMessage(), req, Map.of());
 }
 @ExceptionHandler(Exception.class)
 public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest req) {
  log.error("Unhandled request failure at {}", req.getRequestURI(), ex);
  return build(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", req, Map.of());
 }
 private ResponseEntity<ApiErrorResponse> build(HttpStatus status, String message, HttpServletRequest req, Map<String,String> fields) {
  ApiErrorResponse body = new ApiErrorResponse(LocalDateTime.now(), status.value(), status.getReasonPhrase(), message, req.getRequestURI(), fields);
  return ResponseEntity.status(status).body(body);
 }
}
