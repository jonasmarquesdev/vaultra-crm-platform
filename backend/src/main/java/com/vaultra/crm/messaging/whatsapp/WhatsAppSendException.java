package com.vaultra.crm.messaging.whatsapp;

public class WhatsAppSendException extends RuntimeException {

    public WhatsAppSendException(String message, Throwable cause) {
        super(message, cause);
    }
}
