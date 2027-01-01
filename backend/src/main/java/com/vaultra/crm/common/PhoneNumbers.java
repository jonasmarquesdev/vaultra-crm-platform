package com.vaultra.crm.common;

/**
 * Telefones são armazenados apenas com dígitos (formato E.164 sem o "+"), o mesmo formato do {@code wa_id}
 * do WhatsApp. Isso permite vincular mensagens recebidas ao lead pelo telefone.
 */
public final class PhoneNumbers {

    private static final String BRAZIL = "55";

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
     * Telefone digitado por quem não é da equipe, como o visitante do site. Sem "+", um número com até 11 dígitos é do
     * Brasil e recebe o 55, como no formulário de lead da tela; o zero antes do DDD é descartado.
     */
    public static String normalizeWithCountryCode(String raw) {
        String digits = normalize(raw);
        if (digits == null) {
            return null;
        }
        if (raw.trim().startsWith("+")) {
            return digits;
        }
        String number = digits.replaceFirst("^0+", "");
        return number.length() <= 11 ? BRAZIL + number : number;
    }

    /** Se dá para ligar: no Brasil, DDI, DDD e número (12 dígitos no fixo); de outro país, de 10 a 15 dígitos. */
    public static boolean isComplete(String digits) {
        return digits != null && digits.length() <= 15 && digits.length() >= (digits.startsWith(BRAZIL) ? 12 : 10);
    }

    /**
     * Dígitos de um termo de busca digitado como telefone ("(11) 98888", "+55 11"). Com letras devolve {@code null}:
     * em "Plano 2", o 2 faz parte do nome e não deve trazer todo telefone que tenha um 2.
     */
    public static String searchDigits(String term) {
        return term != null && term.matches("[\\d\\s()+.-]+") ? normalize(term) : null;
    }
}
