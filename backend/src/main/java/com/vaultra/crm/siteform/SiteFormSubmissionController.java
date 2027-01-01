package com.vaultra.crm.siteform;

import com.vaultra.crm.siteform.SiteFormDtos.SiteLeadRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Recebe o formulário do site da empresa. Público: quem envia é o visitante, sem login. */
@RestController
@RequestMapping("/api/site/{key}/leads")
public class SiteFormSubmissionController {

    private final SiteFormSubmissionService submissionService;

    public SiteFormSubmissionController(SiteFormSubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    /** A resposta nunca diz se a pessoa já era lead da empresa. */
    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receive(@PathVariable String key,
                        @RequestHeader(name = HttpHeaders.ORIGIN, required = false) String origin,
                        @Valid @RequestBody SiteLeadRequest request, HttpServletRequest http) {
        submissionService.receive(key, origin, http.getRemoteAddr(), request);
    }
}
