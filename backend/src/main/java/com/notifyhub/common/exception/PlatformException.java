package com.notifyhub.common.exception;

import org.springframework.http.HttpStatus;

public abstract class PlatformException extends RuntimeException {

    private final String code;
    private final HttpStatus httpStatus;

    protected PlatformException(String code, HttpStatus httpStatus, String message) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    protected PlatformException(String code, HttpStatus httpStatus, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}

