package com.vaultra.crm.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Violação de regra de negócio. O {@code code} é estável e pode ser usado pelo frontend para tratar o erro.
 */
public class BusinessException extends RuntimeException {

    private final String code;
    private final HttpStatus status;

    public BusinessException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public BusinessException(String code, String message) {
        this(code, message, HttpStatus.UNPROCESSABLE_ENTITY);
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
