package com.example.scheduledevelop.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when a requested resource does not exist (404 Not Found).
 */
public class NotFoundException extends CustomException {

    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
