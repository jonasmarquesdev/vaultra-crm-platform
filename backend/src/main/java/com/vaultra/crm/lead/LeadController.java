package com.vaultra.crm.lead;

import com.vaultra.crm.common.web.PageResponse;
import com.vaultra.crm.lead.LeadDtos.LeadRequest;
import com.vaultra.crm.lead.LeadDtos.LeadResponse;
import com.vaultra.crm.lead.LeadDtos.LeadSummary;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/leads")
public class LeadController {

    private final LeadService leadService;

    public LeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    /**
     * Exemplo: {@code GET /api/leads?search=ana&status=NEW&interestId=<uuid>&page=0&size=20&sort=createdAt,desc}. Além dos
     * campos do lead, {@code sort} aceita {@code lastContactAt}.
     *
     * @param searchInterest se {@code search} também procura no nome do interesse. Fica desligado para quem escolhe um
     *                       lead pelo nome: "Pat" traria todos os de "Planejamento patrimonial" na frente da Patrícia.
     */
    @GetMapping
    public PageResponse<LeadResponse> search(AuthenticatedUser user,
                                             @RequestParam(required = false) String search,
                                             @RequestParam(defaultValue = "false") boolean searchInterest,
                                             @RequestParam(required = false) LeadStatus status,
                                             @RequestParam(required = false) LeadSource source,
                                             @RequestParam(required = false) UUID ownerId,
                                             @RequestParam(required = false) UUID interestId,
                                             @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
                                             Pageable pageable) {
        return leadService.search(user, search, searchInterest, status, source, ownerId, interestId, pageable);
    }

    @GetMapping("/summary")
    public LeadSummary summary(AuthenticatedUser user) {
        return leadService.summary(user);
    }

    @GetMapping("/{id}")
    public LeadResponse get(AuthenticatedUser user, @PathVariable UUID id) {
        return leadService.get(user, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeadResponse create(AuthenticatedUser user, @Valid @RequestBody LeadRequest request) {
        return leadService.create(user, request);
    }

    @PutMapping("/{id}")
    public LeadResponse update(AuthenticatedUser user, @PathVariable UUID id, @Valid @RequestBody LeadRequest request) {
        return leadService.update(user, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(AuthenticatedUser user, @PathVariable UUID id) {
        leadService.delete(user, id);
    }
}
