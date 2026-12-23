package com.vaultra.crm.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vaultra.crm.config.AppProperties;
import com.vaultra.crm.tenant.SubscriptionStatus;
import com.vaultra.crm.tenant.TenantRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Bloqueia o uso do CRM por empresas sem assinatura ativa (HTTP 402), mantendo liberados os endpoints
 * necessários para regularizar a situação ou encerrar a empresa: autenticação, cobrança, dados da empresa e webhooks.
 */
@Component
public class SubscriptionAccessFilter extends OncePerRequestFilter {

    private static final List<String> ALWAYS_ALLOWED_PREFIXES = List.of(
            "/api/auth/", "/api/billing/", "/api/settings/company", "/api/webhooks/", "/actuator/");

    private final TenantRepository tenantRepository;
    private final ObjectMapper objectMapper;
    private final boolean enforceSubscription;

    public SubscriptionAccessFilter(TenantRepository tenantRepository, ObjectMapper objectMapper,
                                    AppProperties properties) {
        this.tenantRepository = tenantRepository;
        this.objectMapper = objectMapper;
        this.enforceSubscription = properties.billing().enforceSubscription();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !enforceSubscription || ALWAYS_ALLOWED_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken)) {
            chain.doFilter(request, response);
            return;
        }

        AuthenticatedUser user = AuthenticatedUserArgumentResolver.current();
        SubscriptionStatus status = tenantRepository.findById(user.tenantId())
                .map(tenant -> tenant.getSubscriptionStatus())
                .orElse(SubscriptionStatus.CANCELED);

        if (status.grantsAccess()) {
            chain.doFilter(request, response);
            return;
        }

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED,
                "A assinatura da empresa não está ativa. Regularize em Configurações > Assinatura.");
        problem.setProperty("code", "SUBSCRIPTION_INACTIVE");
        problem.setProperty("subscriptionStatus", status.name());
        response.setStatus(HttpStatus.PAYMENT_REQUIRED.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
