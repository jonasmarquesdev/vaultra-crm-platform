package com.vaultra.crm.catalog;

import com.vaultra.crm.catalog.CatalogDtos.CatalogItemRequest;
import com.vaultra.crm.catalog.CatalogDtos.CatalogItemResponse;
import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Catálogo de interesses/serviços da empresa. Leitura para todos os perfis; alterações só pelo administrador
 * (ver {@code @PreAuthorize} no controller).
 */
@Service
public class CatalogService {

    public static final int MAX_ITEMS = 50;

    private final CatalogItemRepository repository;

    public CatalogService(CatalogItemRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<CatalogItemResponse> list(AuthenticatedUser user) {
        return repository.findAllByTenantIdOrderByPositionAscNameAsc(user.tenantId()).stream()
                .map(CatalogItemResponse::of)
                .toList();
    }

    @Transactional
    public CatalogItemResponse create(AuthenticatedUser user, CatalogItemRequest request) {
        long count = repository.countByTenantId(user.tenantId());
        if (count >= MAX_ITEMS) {
            throw new BusinessException("CATALOG_LIMIT_REACHED",
                    "O catálogo pode ter no máximo " + MAX_ITEMS + " itens. Desative ou renomeie um item existente.");
        }
        String name = request.name().trim();
        if (repository.existsByTenantIdAndNameIgnoreCase(user.tenantId(), name)) {
            throw nameInUse();
        }
        CatalogItem item = new CatalogItem(user.tenantId(), name, (int) count);
        if (request.active() != null) {
            item.setActive(request.active());
        }
        return CatalogItemResponse.of(repository.save(item));
    }

    @Transactional
    public CatalogItemResponse update(AuthenticatedUser user, UUID id, CatalogItemRequest request) {
        CatalogItem item = load(user.tenantId(), id);
        String name = request.name().trim();
        if (repository.existsByTenantIdAndNameIgnoreCaseAndIdNot(user.tenantId(), name, id)) {
            throw nameInUse();
        }
        item.setName(name);
        if (request.active() != null) {
            item.setActive(request.active());
        }
        return CatalogItemResponse.of(item);
    }

    /** Recebe a lista completa de ids na nova ordem; ids faltando, repetidos ou de outra empresa são recusados. */
    @Transactional
    public List<CatalogItemResponse> reorder(AuthenticatedUser user, List<UUID> ids) {
        List<CatalogItem> items = repository.findAllByTenantIdOrderByPositionAscNameAsc(user.tenantId());
        Map<UUID, CatalogItem> byId = items.stream().collect(Collectors.toMap(CatalogItem::getId, Function.identity()));
        if (ids.size() != items.size() || !byId.keySet().equals(new HashSet<>(ids))) {
            throw new BusinessException("INVALID_CATALOG_ORDER",
                    "A nova ordem precisa conter todos os itens do catálogo, uma vez cada");
        }
        List<CatalogItemResponse> ordered = new ArrayList<>(ids.size());
        for (int position = 0; position < ids.size(); position++) {
            CatalogItem item = byId.get(ids.get(position));
            item.setPosition(position);
            ordered.add(CatalogItemResponse.of(item));
        }
        return ordered;
    }

    /**
     * Catálogo inicial no cadastro da empresa: os itens que o administrador editou na tela de cadastro ou,
     * se não enviou nenhum, os do preset escolhido (padrão: {@link CatalogPreset#DEFAULT}).
     */
    @Transactional
    public void createInitialCatalog(UUID tenantId, CatalogPreset preset, List<String> customItems) {
        List<String> names = sanitize(customItems);
        if (names.isEmpty()) {
            names = (preset == null ? CatalogPreset.DEFAULT : preset).items();
        }
        List<CatalogItem> items = new ArrayList<>(names.size());
        for (int position = 0; position < names.size(); position++) {
            items.add(new CatalogItem(tenantId, names.get(position), position));
        }
        repository.saveAll(items);
    }

    /** Usado pelos leads para validar o interesse informado. */
    @Transactional(readOnly = true)
    public CatalogItem load(UUID tenantId, UUID id) {
        return repository.findByIdAndTenantId(id, tenantId).orElseThrow(() -> new NotFoundException("Interesse"));
    }

    /** Remove vazios e repetidos (sem diferenciar maiúsculas), preservando a ordem; limita a {@link #MAX_ITEMS}. */
    private static List<String> sanitize(List<String> names) {
        if (names == null) {
            return List.of();
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String name : names) {
            if (name != null && !name.isBlank()) {
                String trimmed = name.trim();
                unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
            }
        }
        return unique.values().stream().limit(MAX_ITEMS).toList();
    }

    private static BusinessException nameInUse() {
        return new BusinessException("CATALOG_ITEM_NAME_IN_USE", "Já existe um item com este nome no catálogo",
                HttpStatus.CONFLICT);
    }
}
