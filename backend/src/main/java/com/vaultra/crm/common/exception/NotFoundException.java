package com.vaultra.crm.common.exception;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String resource) {
        super(resource + " não encontrado(a)");
    }
}
