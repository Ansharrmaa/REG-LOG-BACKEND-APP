package com.auth.reglog.service.payment;

import com.auth.reglog.exception.PaymentException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Layer-1 Automated Retry Helper for transient outbound gateway API failures.
 * Uses exponential backoff (500ms -> 1000ms -> 2000ms + jitter) on timeouts, 5xx, and 429 rate limits.
 * Fails fast on non-retryable 4xx validation/auth errors.
 */
@Component
public class GatewayRetryHelper {

    private static final Logger log = LoggerFactory.getLogger(GatewayRetryHelper.class);
    private static final int MAX_ATTEMPTS = 3;
    private static final long INITIAL_BACKOFF_MS = 500L;

    public <T> T executeWithRetry(String providerName, String operation, Supplier<T> action) {
        int attempt = 0;
        while (true) {
            attempt++;
            try {
                return action.get();
            } catch (HttpClientErrorException ex) {
                if (ex.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS && attempt < MAX_ATTEMPTS) {
                    log.warn("[{}] {} hit 429 rate limit on attempt {}/{}; retrying...", providerName, operation, attempt, MAX_ATTEMPTS);
                    sleepBackoff(attempt);
                    continue;
                }
                log.error("[{}] {} client error ({}): {}", providerName, operation, ex.getStatusCode(), ex.getResponseBodyAsString());
                throw new PaymentException(
                    HttpStatus.BAD_GATEWAY,
                    "GATEWAY_REJECTED_REQUEST",
                    providerName + " rejected the payment request. Please verify your payment details or try another method.",
                    true,
                    "RETRY_OR_SWITCH_PROVIDER"
                );
            } catch (HttpServerErrorException | ResourceAccessException ex) {
                if (attempt >= MAX_ATTEMPTS) {
                    log.error("[{}] {} failed after {} attempts: {}", providerName, operation, MAX_ATTEMPTS, ex.getMessage());
                    HttpStatus status = (ex instanceof ResourceAccessException)
                            ? HttpStatus.GATEWAY_TIMEOUT
                            : HttpStatus.SERVICE_UNAVAILABLE;
                    String code = (ex instanceof ResourceAccessException)
                            ? "GATEWAY_TIMEOUT"
                            : "GATEWAY_UNAVAILABLE";
                    throw new PaymentException(
                        status,
                        code,
                        providerName + " is temporarily unreachable. No money was deducted; please retry or switch payment method.",
                        true,
                        "RETRY_OR_SWITCH_PROVIDER"
                    );
                }
                log.warn("[{}] {} transient error on attempt {}/{}: {}", providerName, operation, attempt, MAX_ATTEMPTS, ex.getMessage());
                sleepBackoff(attempt);
            }
        }
    }

    private void sleepBackoff(int attempt) {
        long delayMs = INITIAL_BACKOFF_MS * (1L << (attempt - 1)) + ThreadLocalRandom.current().nextLong(50, 200);
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new PaymentException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "RETRY_INTERRUPTED",
                "Payment request interrupted. Please try again.",
                true,
                "RETRY_PAYMENT"
            );
        }
    }
}
