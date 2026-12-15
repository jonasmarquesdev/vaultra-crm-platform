package com.vaultra.crm.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    /** Criação e edição. {@code active} nulo mantém o valor atual (na criação o item nasce ativo). */
    public record CatalogItemRequest(@NotBlank @Size(max = 80) String name, Boolean active) {
    }

    /** Nova ordem: todos os ids do catálogo da empresa, na ordem desejada. */
    public record ReorderRequest(@NotEmpty @Size(max = CatalogService.MAX_ITEMS) List<@NotNull UUID> ids) {
    }

    public record CatalogItemResponse(UUID id, String name, int position, boolean active) {

        public static CatalogItemResponse of(CatalogItem item) {
            return new CatalogItemResponse(item.getId(), item.getName(), item.getPosition(), item.isActive());
        }
    }

    /** Referência resumida dentro de outras respostas (lead, oportunidade, cliente). */
    public record CatalogRef(UUID id, String name, boolean active) {

        public static CatalogRef of(CatalogItem item) {
            return item == null ? null : new CatalogRef(item.getId(), item.getName(), item.isActive());
        }
    }

    public record PresetResponse(CatalogPreset id, String label, List<String> items, boolean isDefault) {

        public static PresetResponse of(CatalogPreset preset) {
            return new PresetResponse(preset, preset.label(), preset.items(), preset == CatalogPreset.DEFAULT);
        }
    }
}
