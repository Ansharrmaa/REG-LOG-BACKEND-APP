package com.auth.reglog.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * Standard error response envelope returned by GlobalExceptionHandler.
 * Never includes stack traces, SQL, passwords, or other sensitive data.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    private Instant timestamp;
    private int status;
    private String error;
    private String message;
    private String path;

    /** Field-level validation errors. Null when not a validation failure. */
    private Map<String, String> fieldErrors;

    /** Machine-readable code for payment & retryable errors (e.g. GATEWAY_TIMEOUT, INSUFFICIENT_STOCK). */
    private String errorCode;
    private Boolean retryable;
    private String suggestedAction;
    private String orderNumber;
    private Integer remainingRetries;

    public ErrorResponse() {
    }

    public ErrorResponse(Instant timestamp, int status, String error, String message, String path, Map<String, String> fieldErrors) {
        this.timestamp = timestamp;
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.fieldErrors = fieldErrors;
    }

    public ErrorResponse(Instant timestamp, int status, String error, String message, String path, Map<String, String> fieldErrors,
                         String errorCode, Boolean retryable, String suggestedAction, String orderNumber, Integer remainingRetries) {
        this(timestamp, status, error, message, path, fieldErrors);
        this.errorCode = errorCode;
        this.retryable = retryable;
        this.suggestedAction = suggestedAction;
        this.orderNumber = orderNumber;
        this.remainingRetries = remainingRetries;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Instant timestamp;
        private int status;
        private String error;
        private String message;
        private String path;
        private Map<String, String> fieldErrors;
        private String errorCode;
        private Boolean retryable;
        private String suggestedAction;
        private String orderNumber;
        private Integer remainingRetries;

        public Builder timestamp(Instant timestamp) { this.timestamp = timestamp; return this; }
        public Builder status(int status) { this.status = status; return this; }
        public Builder error(String error) { this.error = error; return this; }
        public Builder message(String message) { this.message = message; return this; }
        public Builder path(String path) { this.path = path; return this; }
        public Builder fieldErrors(Map<String, String> fieldErrors) { this.fieldErrors = fieldErrors; return this; }
        public Builder errorCode(String errorCode) { this.errorCode = errorCode; return this; }
        public Builder retryable(Boolean retryable) { this.retryable = retryable; return this; }
        public Builder suggestedAction(String suggestedAction) { this.suggestedAction = suggestedAction; return this; }
        public Builder orderNumber(String orderNumber) { this.orderNumber = orderNumber; return this; }
        public Builder remainingRetries(Integer remainingRetries) { this.remainingRetries = remainingRetries; return this; }

        public ErrorResponse build() {
            return new ErrorResponse(timestamp, status, error, message, path, fieldErrors,
                    errorCode, retryable, suggestedAction, orderNumber, remainingRetries);
        }
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Map<String, String> getFieldErrors() { return fieldErrors; }
    public void setFieldErrors(Map<String, String> fieldErrors) { this.fieldErrors = fieldErrors; }

    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }

    public Boolean getRetryable() { return retryable; }
    public void setRetryable(Boolean retryable) { this.retryable = retryable; }

    public String getSuggestedAction() { return suggestedAction; }
    public void setSuggestedAction(String suggestedAction) { this.suggestedAction = suggestedAction; }

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }

    public Integer getRemainingRetries() { return remainingRetries; }
    public void setRemainingRetries(Integer remainingRetries) { this.remainingRetries = remainingRetries; }
}
