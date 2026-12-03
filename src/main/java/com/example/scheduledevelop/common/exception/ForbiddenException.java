package com.example.scheduledevelop.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when an authenticated user attempts an action without ownership/permission (403 Forbidden).
 */
public class ForbiddenException extends CustomException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
