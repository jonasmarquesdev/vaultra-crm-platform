package com.vaultra.crm.search;

import com.vaultra.crm.deal.DealService;
import com.vaultra.crm.lead.LeadService;
import com.vaultra.crm.messaging.ConversationDtos.ConversationFilter;
import com.vaultra.crm.messaging.ConversationService;
import com.vaultra.crm.search.SearchDtos.ConversationMatch;
import com.vaultra.crm.search.SearchDtos.LeadMatch;
import com.vaultra.crm.search.SearchDtos.SearchResponse;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Busca global (topo do app). Não tem regra de acesso própria: consulta os serviços de cada módulo, e o resultado é
 * o que a pessoa já veria na tela de Leads, no Atendimento e no Funil.
 */
@Service
public class SearchService {

    private static final int MIN_TERM_LENGTH = 2;
    private static final int RESULTS_PER_TYPE = 5;

    private final LeadService leadService;
    private final ConversationService conversationService;
    private final DealService dealService;

    public SearchService(LeadService leadService, ConversationService conversationService, DealService dealService) {
        this.leadService = leadService;
        this.conversationService = conversationService;
        this.dealService = dealService;
    }

    @Transactional(readOnly = true)
    public SearchResponse search(AuthenticatedUser user, String query) {
        String term = query.trim();
        if (term.length() < MIN_TERM_LENGTH) {
            return SearchResponse.EMPTY;
        }
        PageRequest mostRecent = PageRequest.of(0, RESULTS_PER_TYPE, Sort.by("updatedAt").descending());
        return new SearchResponse(
                leadService.search(user, term, false, null, null, null, null, mostRecent).content().stream()
                        .map(LeadMatch::of).toList(),
                // A caixa de entrada já vem ordenada pela última mensagem. As encerradas também são encontradas.
                conversationService.inbox(user, ConversationFilter.ALL, term, PageRequest.of(0, RESULTS_PER_TYPE))
                        .content().stream().map(ConversationMatch::of).toList(),
                dealService.search(user, term, mostRecent));
    }
}
