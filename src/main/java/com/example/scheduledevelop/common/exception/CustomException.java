package com.example.scheduledevelop.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base runtime exception carrying an HTTP status for consistent API error responses.
 */
@Getter
public abstract class CustomException extends RuntimeException {

    private final HttpStatus status;

    protected CustomException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
