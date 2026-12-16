package com.vaultra.crm.followup;

/** Tipo da tarefa. Os três últimos são os acompanhamentos de pós-venda. */
public enum FollowUpKind {
    FOLLOW_UP,
    /** Revisão periódica da carteira/planejamento. */
    REVIEW,
    /** Renovação de contrato, seguro, consórcio etc. */
    RENEWAL,
    /** Contato de relacionamento, sem pauta comercial. */
    CHECK_IN
}
