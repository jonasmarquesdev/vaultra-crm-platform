package com.vaultra.crm.common;

/**
 * Telefones são armazenados apenas com dígitos (formato E.164 sem o "+"), o mesmo formato do {@code wa_id}
 * do WhatsApp. Isso permite vincular mensagens recebidas ao lead pelo telefone.
 */
public final class PhoneNumbers {

    private PhoneNumbers() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String digits = raw.replaceAll("\\D", "");
        return digits.isEmpty() ? null : digits;
    }
}
