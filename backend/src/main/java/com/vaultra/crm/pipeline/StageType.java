package com.vaultra.crm.pipeline;

public enum StageType {
    /** Etapa em andamento: o valor conta como pipeline. */
    OPEN,
    /** Fechado ganho. */
    WON,
    /** Fechado perdido. */
    LOST
}
