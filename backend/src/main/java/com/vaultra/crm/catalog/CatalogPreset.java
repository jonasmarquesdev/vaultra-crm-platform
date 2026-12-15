package com.vaultra.crm.catalog;

import java.util.List;

/**
 * Sugestões iniciais do catálogo oferecidas no cadastro da empresa. São só um ponto de partida: os itens
 * criados podem ser renomeados, reordenados e desativados depois.
 * <p>
 * {@link #MISTO} é o padrão quando a empresa não escolhe nada; a migração V2 usa a mesma lista para as
 * empresas que já existiam.
 */
public enum CatalogPreset {

    PLANEJAMENTO("Planejamento Financeiro & Patrimonial", List.of(
            "Planejamento financeiro",
            "Planejamento patrimonial e sucessório",
            "Previdência privada",
            "Seguros e proteção",
            "Aposentadoria")),

    INVESTIMENTOS("Consultoria de Investimentos", List.of(
            "Consultoria de investimentos",
            "Carteira administrada",
            "Renda fixa",
            "Renda variável",
            "Investimentos no exterior")),

    BPO("BPO / Gestão Empresarial", List.of(
            "BPO financeiro",
            "Fluxo de caixa",
            "Contas a pagar e receber",
            "Planejamento tributário",
            "Crédito empresarial")),

    MISTO("Misto", List.of(
            "Planejamento financeiro",
            "Investimentos",
            "Previdência privada",
            "Seguros",
            "Consórcio",
            "BPO financeiro"));

    public static final CatalogPreset DEFAULT = MISTO;

    private final String label;
    private final List<String> items;

    CatalogPreset(String label, List<String> items) {
        this.label = label;
        this.items = items;
    }

    public String label() {
        return label;
    }

    public List<String> items() {
        return items;
    }
}
