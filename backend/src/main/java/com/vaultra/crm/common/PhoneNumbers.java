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

    /**
     * Dígitos de um termo de busca digitado como telefone ("(11) 98888", "+55 11"). Com letras devolve {@code null}:
     * em "Plano 2", o 2 faz parte do nome e não deve trazer todo telefone que tenha um 2.
     */
    public static String searchDigits(String term) {
        return term != null && term.matches("[\\d\\s()+.-]+") ? normalize(term) : null;
    }
}
