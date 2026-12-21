package com.vaultra.crm.billing;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.config.AppProperties;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.tenant.SubscriptionStatus;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.tenant.TenantRepository;
import com.vaultra.crm.user.Membership;
import com.vaultra.crm.user.MembershipRepository;
import com.vaultra.crm.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class BillingService {

    private final TenantRepository tenantRepository;
    private final MembershipRepository membershipRepository;
    private final StripeGateway stripeGateway;
    private final AppProperties properties;

    public BillingService(TenantRepository tenantRepository, MembershipRepository membershipRepository,
                          StripeGateway stripeGateway, AppProperties properties) {
        this.tenantRepository = tenantRepository;
        this.membershipRepository = membershipRepository;
        this.stripeGateway = stripeGateway;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public SubscriptionResponse subscription(AuthenticatedUser user) {
        Tenant tenant = loadTenant(user);
        return new SubscriptionResponse(tenant.getSubscriptionStatus(), tenant.getSeatLimit(),
                membershipRepository.countByTenantIdAndActiveTrue(tenant.getId()), tenant.getCurrentPeriodEnd(),
                tenant.getStripeCustomerId() != null);
    }

    /**
     * Cria o customer no Stripe (se necessário) e devolve a URL do Checkout. O id do customer é mantido mesmo se
     * a criação da sessão falhar, para não gerar customers duplicados na próxima tentativa.
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public String startCheckout(AuthenticatedUser user) {
        Tenant tenant = loadTenant(user);
        if (tenant.getSubscriptionStatus() == SubscriptionStatus.ACTIVE
                || tenant.getSubscriptionStatus() == SubscriptionStatus.PAST_DUE) {
            throw new BusinessException("SUBSCRIPTION_ALREADY_ACTIVE",
                    "A empresa já possui assinatura. Use o portal para alterar plano ou assentos.", HttpStatus.CONFLICT);
        }
        if (tenant.getStripeCustomerId() == null) {
            User admin = membershipRepository.findByTenantIdAndUserId(user.tenantId(), user.userId())
                    .map(Membership::getUser)
                    .orElseThrow(() -> new NotFoundException("Usuário"));
            tenant.setStripeCustomerId(stripeGateway.createCustomer(tenant, admin.getEmail()));
        }
        long seats = Math.max(properties.billing().defaultSeats(),
                membershipRepository.countByTenantIdAndActiveTrue(tenant.getId()));
        return stripeGateway.createCheckoutSession(tenant, seats);
    }

    @Transactional(readOnly = true)
    public String openPortal(AuthenticatedUser user) {
        Tenant tenant = loadTenant(user);
        if (tenant.getStripeCustomerId() == null) {
            throw new BusinessException("NO_STRIPE_CUSTOMER", "A empresa ainda não iniciou uma assinatura");
        }
        return stripeGateway.createPortalSession(tenant.getStripeCustomerId());
    }

    private Tenant loadTenant(AuthenticatedUser user) {
        return tenantRepository.findById(user.tenantId()).orElseThrow(() -> new NotFoundException("Empresa"));
    }

    public record SubscriptionResponse(SubscriptionStatus status, int seatLimit, long seatsUsed,
                                       Instant currentPeriodEnd, boolean hasBillingAccount) {
    }
}
