package com.vaultra.crm.common.web;

import com.vaultra.crm.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** Períodos que a API recebe em dias. */
public final class PeriodDays {

    private static final int MAX = 3650;

    private PeriodDays() {
    }

    /** @param name nome do parâmetro, para a mensagem de erro. */
    public static void check(String name, int value) {
        if (value < 1 || value > MAX) {
            throw new BusinessException("INVALID_PERIOD", name + " deve estar entre 1 e " + MAX + " dias",
                    HttpStatus.BAD_REQUEST);
        }
    }
}
