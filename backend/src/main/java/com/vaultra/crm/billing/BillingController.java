package com.vaultra.crm.billing;

import com.vaultra.crm.billing.BillingService.SubscriptionResponse;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/billing")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping("/subscription")
    public SubscriptionResponse subscription(AuthenticatedUser user) {
        return billingService.subscription(user);
    }

    @PostMapping("/checkout")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public RedirectResponse checkout(AuthenticatedUser user) {
        return new RedirectResponse(billingService.startCheckout(user));
    }

    @PostMapping("/portal")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public RedirectResponse portal(AuthenticatedUser user) {
        return new RedirectResponse(billingService.openPortal(user));
    }

    public record RedirectResponse(String url) {
    }
}
