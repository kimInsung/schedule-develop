package com.example.scheduledevelop.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when authentication is missing or credentials are invalid (401 Unauthorized).
 */
public class UnauthorizedException extends CustomException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
