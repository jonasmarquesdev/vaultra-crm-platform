package com.vaultra.crm.search;

import com.vaultra.crm.deal.DealDtos.DealMatch;
import com.vaultra.crm.lead.LeadDtos.LeadResponse;
import com.vaultra.crm.lead.LeadStatus;
import com.vaultra.crm.messaging.ConversationDtos.ConversationSummary;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SearchDtos {

    private SearchDtos() {
    }

    /** Poucos resultados de cada tipo: a busca serve para chegar ao registro, não para listar. */
    public record SearchResponse(List<LeadMatch> leads, List<ConversationMatch> conversations, List<DealMatch> deals) {

        static final SearchResponse EMPTY = new SearchResponse(List.of(), List.of(), List.of());
    }

    public record LeadMatch(UUID id, String name, String phone, String email, LeadStatus status) {

        static LeadMatch of(LeadResponse lead) {
            return new LeadMatch(lead.id(), lead.name(), lead.phone(), lead.email(), lead.status());
        }
    }

    public record ConversationMatch(UUID id, String contactName, String contactPhone, String lastMessagePreview,
                                    Instant lastMessageAt) {

        static ConversationMatch of(ConversationSummary conversation) {
            return new ConversationMatch(conversation.id(), conversation.contactName(), conversation.contactPhone(),
                    conversation.lastMessagePreview(), conversation.lastMessageAt());
        }
    }
}
