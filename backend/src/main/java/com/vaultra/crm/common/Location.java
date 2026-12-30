package com.vaultra.crm.common;

import com.vaultra.crm.common.exception.BusinessException;

/** Cidade e UF, que só existem juntas: as duas preenchidas ou as duas nulas. */
public record Location(String city, Uf state) {

    public Location {
        city = city == null || city.isBlank() ? null : city.trim();
        if ((city == null) != (state == null)) {
            throw new BusinessException("INCOMPLETE_LOCATION", "Informe a cidade e o estado, ou deixe os dois vazios");
        }
    }
}
