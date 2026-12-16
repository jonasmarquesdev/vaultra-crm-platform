package com.vaultra.crm.followup;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Repetição de uma tarefa. Ao concluir uma tarefa recorrente, a próxima ocorrência é criada. */
public enum Recurrence {
    NONE(0),
    MONTHLY(1),
    QUARTERLY(3),
    SEMIANNUAL(6),
    ANNUAL(12);

    private final int months;

    Recurrence(int months) {
        this.months = months;
    }

    public boolean repeats() {
        return months > 0;
    }

    /**
     * Próximo vencimento: um período após o vencimento atual, no fuso da empresa (mantém dia e hora).
     * Se isso ainda cair no passado (tarefa concluída com muito atraso), conta a partir de agora.
     */
    public Instant next(Instant dueAt, Instant now, ZoneId zone) {
        ZonedDateTime next = dueAt.atZone(zone).plusMonths(months);
        if (next.toInstant().isBefore(now)) {
            next = now.atZone(zone).withHour(next.getHour()).withMinute(next.getMinute()).withSecond(0).withNano(0)
                    .plusMonths(months);
        }
        return next.toInstant();
    }
}
