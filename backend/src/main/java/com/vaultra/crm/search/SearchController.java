package com.vaultra.crm.search;

import com.vaultra.crm.search.SearchDtos.SearchResponse;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    /** Busca do topo do app. Exemplo: {@code GET /api/search?q=fernanda}. */
    @GetMapping
    public SearchResponse search(AuthenticatedUser user, @RequestParam(defaultValue = "") String q) {
        return searchService.search(user, q);
    }
}
