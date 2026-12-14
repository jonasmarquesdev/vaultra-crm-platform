package com.vaultra.crm.billing;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/webhooks/stripe")
public class StripeWebhookController {

    private static final Logger log = LoggerFactory.getLogger(StripeWebhookController.class);

    private final StripeGateway stripeGateway;
    private final StripeWebhookService webhookService;

    public StripeWebhookController(StripeGateway stripeGateway, StripeWebhookService webhookService) {
        this.stripeGateway = stripeGateway;
        this.webhookService = webhookService;
    }

    /**
     * O corpo precisa chegar intacto (String) para a verificação da assinatura. Em caso de erro de processamento
     * a resposta é 5xx e o Stripe reenvia o evento automaticamente.
     */
    @PostMapping
    public ResponseEntity<Void> receive(@RequestBody String payload,
                                        @RequestHeader(name = "Stripe-Signature", required = false) String signature) {
        Event event;
        try {
            event = stripeGateway.parseWebhook(payload, signature);
        } catch (SignatureVerificationException e) {
            log.warn("Webhook do Stripe com assinatura inválida: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        }
        webhookService.handle(event);
        return ResponseEntity.ok().build();
    }
}
