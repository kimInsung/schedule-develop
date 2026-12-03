package com.example.scheduledevelop.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when request input validation fails (400 Bad Request).
 */
public class BadRequestException extends CustomException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
