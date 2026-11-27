package com.auth.reglog.exception;

import org.springframework.http.HttpStatus;

/**
 * Structured payment exception carrying machine-readable error codes and retry guidance.
 */
public class PaymentException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;
    private final boolean retryable;
    private final String suggestedAction;
    private final String orderNumber;
    private final Integer remainingRetries;

    public PaymentException(HttpStatus status, String errorCode, String message, boolean retryable, String suggestedAction) {
        this(status, errorCode, message, retryable, suggestedAction, null, null);
    }

    public PaymentException(HttpStatus status, String errorCode, String message, boolean retryable,
                            String suggestedAction, String orderNumber, Integer remainingRetries) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
        this.retryable = retryable;
        this.suggestedAction = suggestedAction;
        this.orderNumber = orderNumber;
        this.remainingRetries = remainingRetries;
    }

    public HttpStatus getStatus() { return status; }
    public String getErrorCode() { return errorCode; }
    public boolean isRetryable() { return retryable; }
    public String getSuggestedAction() { return suggestedAction; }
    public String getOrderNumber() { return orderNumber; }
    public Integer getRemainingRetries() { return remainingRetries; }
}
