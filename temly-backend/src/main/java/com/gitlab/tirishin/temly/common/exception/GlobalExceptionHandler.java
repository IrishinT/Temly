package com.gitlab.tirishin.temly.common.exception;

import com.gitlab.tirishin.temly.common.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final MessageSource messageSource;

    /**
     * 404
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleResourceNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request
    ) {
        String errorCode = ex.getErrorCode();

        log.warn("Resource not found: {} | Details: {} | IP: {} | Path: {}",
                ex.getErrorCode(), ex.getMessage(), getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.NOT_FOUND, errorCode, request);
    }

    /**
     * 404 для путей, которые не сопоставлены ни с одним эндпоинтом
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request
    ) {
        log.debug("No endpoint for path: {} | IP: {}", request.getRequestURI(), getClientIp(request));

        return buildResponse(HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND, request);
    }

    /**
     * 2. Дубликат/Конфликт 409
     */
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleDuplicateResource(
            DuplicateResourceException ex,
            HttpServletRequest request
    ) {
        String errorCode = ex.getErrorCode();

        log.warn("Resource conflict: {} | Details: {} | IP: {} | Path: {}",
                ex.getErrorCode(), ex.getMessage(), getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.CONFLICT, errorCode, request);
    }

    /**
     * Некорректная бизнес-логика (400 Bad Request)
     */
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleBadRequest(
            BadRequestException ex,
            HttpServletRequest request
    ) {
        String errorCode = ex.getErrorCode();

        log.warn("Bad request: {} | Details: {} | IP: {} | Path: {}",
                ex.getErrorCode(), ex.getMessage(), getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.BAD_REQUEST, errorCode, request);
    }

    /**
     * Ошибки валидации (400 Bad Request)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        log.warn("Validation failed | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI());

        ErrorResponse response = ErrorResponse.ofValidation(
                HttpStatus.BAD_REQUEST.value(),
                ErrorCode.VALIDATION_FAILED,
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                resolveMessage(ErrorCode.VALIDATION_FAILED),
                request.getRequestURI(),
                errors
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Неверный логин или пароль (401 Unauthorized)
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleBadCredentials(
            BadCredentialsException ex,
            HttpServletRequest request
    ) {
        log.info("Auth failed with bad credentials | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.UNAUTHORIZED, ErrorCode.BAD_CREDENTIALS, request);
    }

    /**
     * Нет действующей аутентификации: токен отсутствует, недействителен или истек (401 Unauthorized).
     * По этому статусу клиент обновляет access-токен через /auth/refresh.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleAuthentication(
            AuthenticationException ex,
            HttpServletRequest request
    ) {
        log.info("Unauthenticated request | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.UNAUTHORIZED, ErrorCode.JWT_INVALID, request);
    }

    /**
     * Попытка входа в неподтвержденный аккаунт (403 Forbidden)
     */
    @ExceptionHandler(org.springframework.security.authentication.DisabledException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleDisabledAccount(
            org.springframework.security.authentication.DisabledException ex,
            HttpServletRequest request
    ) {
        log.info("Auth failed: account is disabled or not verified | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.FORBIDDEN, ErrorCode.USER_NOT_VERIFIED, request);
    }

    /**
     * 403 Forbidden
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        log.info("Access denied | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.FORBIDDEN, ErrorCode.ACCESS_DENIED, request);
    }

    /**
     * 403 Forbidden (custom)
     */
    @ExceptionHandler(com.gitlab.tirishin.temly.common.exception.AccessDeniedException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleAccessDenied(
            com.gitlab.tirishin.temly.common.exception.AccessDeniedException ex,
            HttpServletRequest request
    ) {
        log.warn("Access denied: {} | Details: {} | IP: {} | Path: {}",
                ex.getErrorCode(), ex.getMessage(), getClientIp(request), request.getRequestURI());

        // Код берём из исключения, чтобы клиент видел конкретную причину запрета
        return buildResponse(HttpStatus.FORBIDDEN, ex.getErrorCode(), request);
    }

    /**
     * Превышен лимит инстанса или функция отключена настройками (403 Forbidden)
     */
    @ExceptionHandler(LimitExceededException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleLimitExceeded(
            LimitExceededException ex,
            HttpServletRequest request
    ) {
        log.warn("Limit exceeded: {} | Details: {} | IP: {} | Path: {}",
                ex.getErrorCode(), ex.getMessage(), getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.FORBIDDEN, ex.getErrorCode(), request);
    }

    @ExceptionHandler(ReportExportBusyException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleReportExportBusy(HttpServletRequest request) {
        log.debug("Excel export rejected: all generation slots are occupied | Path: {}", request.getRequestURI());
        return buildResponse(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.SERVICE_UNAVAILABLE, request);
    }

    /**
     * Превышение частоты запросов (429 Too Many Requests)
     */
    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleRateLimit(
            RateLimitException ex,
            HttpServletRequest request
    ) {
        String localizedMessage = resolveMessage(ex.getErrorCode());

        ErrorResponse errorResponse = ErrorResponse.ofRateLimit(
                HttpStatus.TOO_MANY_REQUESTS.value(),
                ex.getErrorCode(),
                HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(),
                localizedMessage,
                request.getRequestURI(),
                ex.getRetryAfterSeconds()
        );

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
                .body(errorResponse);
    }

    /**
     * Тело запроса отсутствует или не читается как JSON (400 Bad Request)
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        log.warn("Malformed request body | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_REQUEST_BODY, request);
    }

    /**
     * Параметр не приводится к нужному типу (400 Bad Request)
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        log.warn("Invalid parameter type: {} | IP: {} | Path: {}",
                ex.getName(), getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_PARAMETER, request);
    }

    /**
     * Не передан обязательный параметр запроса (400 Bad Request)
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleMissingParameter(
            MissingServletRequestParameterException ex,
            HttpServletRequest request
    ) {
        log.warn("Missing parameter: {} | IP: {} | Path: {}",
                ex.getParameterName(), getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.MISSING_PARAMETER, request);
    }

    /**
     * HTTP-метод не поддерживается эндпоинтом (405 Method Not Allowed)
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request
    ) {
        log.info("Method not allowed: {} | IP: {} | Path: {}",
                ex.getMethod(), getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED, request);
    }

    /**
     * Тип содержимого запроса не поддерживается (415 Unsupported Media Type)
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request
    ) {
        log.info("Unsupported media type | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCode.UNSUPPORTED_MEDIA_TYPE, request);
    }

    /**
     * Неизвестное поле в параметре sort (400 Bad Request)
     */
    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleInvalidSort(
            PropertyReferenceException ex,
            HttpServletRequest request
    ) {
        log.warn("Unknown sort property: {} | IP: {} | Path: {}",
                ex.getPropertyName(), getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_SORT, request);
    }

    /**
     * Нарушение ограничений БД, например уникальности (409 Conflict).
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        log.warn("Data integrity violation | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.CONFLICT, ErrorCode.DATA_CONFLICT, request);
    }

    /**
     * Нарушение ограничений параметров метода (400 Bad Request)
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<@NonNull ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request
    ) {
        log.warn("Constraint violation | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI());

        return buildResponse(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, request);
    }

    /**
     * Непредвиденная внутренняя ошибка сервера (500 Internal Server Error)
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<@NonNull ErrorResponse> handleGeneralException(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Unhandled exception caught | IP: {} | Path: {}",
                getClientIp(request), request.getRequestURI(), ex);

        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_SERVER_ERROR, request);
    }

    private String resolveMessage(String messageOrKey) {
        Locale currentLocale = LocaleContextHolder.getLocale();
        try {
            return messageSource.getMessage(messageOrKey, null, currentLocale);
        } catch (NoSuchMessageException e) {
            return messageOrKey;
        }
    }

    private ResponseEntity<@NonNull ErrorResponse> buildResponse(HttpStatus status, String errorCode, HttpServletRequest request) {
        String localizedMessage = resolveMessage(errorCode);

        ErrorResponse response = ErrorResponse.of(
                status.value(),
                errorCode,
                status.getReasonPhrase(),
                localizedMessage,
                request.getRequestURI()
        );
        return ResponseEntity.status(status).body(response);
    }

    /**
     * Извлекает реальный IP адрес клиента, учитывая возможные прокси-сервера.
     */
    private String getClientIp(HttpServletRequest request) {
        String ipAddress = request.getHeader("X-Forwarded-For");
        if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
            ipAddress = request.getRemoteAddr();
        }

        // В случае цепочки прокси-серверов в X-Forwarded-For могут прийти несколько IP через запятую.
        // Первый IP - это оригинальный клиент.
        if (ipAddress != null && ipAddress.contains(",")) {
            ipAddress = ipAddress.split(",")[0].trim();
        }

        return ipAddress != null ? ipAddress : "Unknown IP";
    }
}
