package com.vaultra.crm.catalog;

import com.vaultra.crm.catalog.CatalogDtos.CatalogItemRequest;
import com.vaultra.crm.catalog.CatalogDtos.CatalogItemResponse;
import com.vaultra.crm.catalog.CatalogDtos.ReorderRequest;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Catálogo de interesses/serviços. Todos os perfis leem (formulários e filtros); só o administrador altera.
 */
@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    /** Todos os itens, ativos e inativos, na ordem definida pela empresa. */
    @GetMapping
    public List<CatalogItemResponse> list(AuthenticatedUser user) {
        return catalogService.list(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public CatalogItemResponse create(AuthenticatedUser user, @Valid @RequestBody CatalogItemRequest request) {
        return catalogService.create(user, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public CatalogItemResponse update(AuthenticatedUser user, @PathVariable UUID id,
                                      @Valid @RequestBody CatalogItemRequest request) {
        return catalogService.update(user, id, request);
    }

    @PutMapping("/order")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public List<CatalogItemResponse> reorder(AuthenticatedUser user, @Valid @RequestBody ReorderRequest request) {
        return catalogService.reorder(user, request.ids());
    }
}
