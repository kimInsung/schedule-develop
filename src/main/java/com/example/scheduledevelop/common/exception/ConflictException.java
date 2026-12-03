package com.example.scheduledevelop.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when a unique resource constraint such as email conflicts (409 Conflict).
 */
public class ConflictException extends CustomException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
