package com.vaultra.crm.billing;

import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.Invoice;
import com.stripe.model.StripeObject;
import com.stripe.model.Subscription;
import com.stripe.model.SubscriptionItem;
import com.stripe.model.checkout.Session;
import com.vaultra.crm.notification.NotificationContent;
import com.vaultra.crm.notification.NotificationService;
import com.vaultra.crm.notification.NotificationType;
import com.vaultra.crm.security.TenantLookup;
import com.vaultra.crm.security.TenantScope;
import com.vaultra.crm.tenant.SubscriptionStatus;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.tenant.TenantRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Mantém o status da assinatura de cada empresa sincronizado com o Stripe.
 * <p>
 * O Stripe não garante a ordem de entrega. Por isso o estado da assinatura (status, assentos, fim do período)
 * vem sempre do objeto {@link Subscription}; eventos de fatura só ajustam o status quando isso é seguro.
 */
@Service
public class StripeWebhookService {

    private static final Logger log = LoggerFactory.getLogger(StripeWebhookService.class);

    private final TenantRepository tenantRepository;
    private final ProcessedStripeEventRepository processedEventRepository;
    private final StripeGateway stripeGateway;
    private final TenantLookup tenantLookup;
    private final TenantScope tenantScope;
    private final NotificationService notificationService;

    public StripeWebhookService(TenantRepository tenantRepository,
                                ProcessedStripeEventRepository processedEventRepository, StripeGateway stripeGateway,
                                TenantLookup tenantLookup, TenantScope tenantScope,
                                NotificationService notificationService) {
        this.tenantRepository = tenantRepository;
        this.processedEventRepository = processedEventRepository;
        this.stripeGateway = stripeGateway;
        this.tenantLookup = tenantLookup;
        this.tenantScope = tenantScope;
        this.notificationService = notificationService;
    }

    @Transactional
    public void handle(Event event) {
        if (processedEventRepository.existsById(event.getId())) {
            log.debug("Evento Stripe {} já processado", event.getId());
            return;
        }
        switch (event.getType()) {
            case "checkout.session.completed" -> onCheckoutCompleted((Session) dataObject(event));
            case "customer.subscription.created", "customer.subscription.updated" ->
                    onSubscriptionChanged((Subscription) dataObject(event));
            case "customer.subscription.deleted" -> onSubscriptionDeleted((Subscription) dataObject(event));
            case "invoice.paid" -> onInvoicePaid((Invoice) dataObject(event));
            case "invoice.payment_failed" -> onInvoicePaymentFailed((Invoice) dataObject(event));
            default -> log.debug("Evento Stripe ignorado: {}", event.getType());
        }
        processedEventRepository.save(new ProcessedStripeEvent(event.getId(), event.getType()));
    }

    private void onCheckoutCompleted(Session session) {
        if (session.getClientReferenceId() == null || session.getSubscription() == null) {
            return;
        }
        UUID tenantId = UUID.fromString(session.getClientReferenceId());
        tenantScope.bind(tenantId);
        tenantRepository.findById(tenantId).ifPresentOrElse(tenant -> {
            if (tenant.getStripeCustomerId() == null) {
                tenant.setStripeCustomerId(session.getCustomer());
            }
            apply(tenant, stripeGateway.retrieveSubscription(session.getSubscription()));
        }, () -> log.warn("Checkout concluído para empresa inexistente: {}", session.getClientReferenceId()));
    }

    private void onSubscriptionChanged(Subscription subscription) {
        findTenant(subscription.getCustomer()).ifPresent(tenant -> {
            // Ignora assinaturas antigas da mesma empresa (ex.: recriada após cancelamento).
            if (tenant.getStripeSubscriptionId() == null
                    || tenant.getStripeSubscriptionId().equals(subscription.getId())
                    || !"canceled".equals(subscription.getStatus())) {
                apply(tenant, subscription);
            }
        });
    }

    private void onSubscriptionDeleted(Subscription subscription) {
        findTenant(subscription.getCustomer())
                .filter(tenant -> Objects.equals(tenant.getStripeSubscriptionId(), subscription.getId()))
                .ifPresent(tenant -> tenant.setSubscriptionStatus(SubscriptionStatus.CANCELED));
    }

    private void onInvoicePaid(Invoice invoice) {
        findTenant(invoice.getCustomer())
                .filter(tenant -> tenant.getSubscriptionStatus() == SubscriptionStatus.PAST_DUE)
                .ifPresent(tenant -> tenant.setSubscriptionStatus(SubscriptionStatus.ACTIVE));
    }

    private void onInvoicePaymentFailed(Invoice invoice) {
        findTenant(invoice.getCustomer())
                .filter(tenant -> tenant.getSubscriptionStatus() == SubscriptionStatus.ACTIVE)
                .ifPresent(tenant -> {
                    tenant.setSubscriptionStatus(SubscriptionStatus.PAST_DUE);
                    notifyPaymentFailed(tenant);
                });
    }

    /** Só na passagem para "pagamento pendente": o Stripe manda mais de um evento para a mesma cobrança recusada. */
    private void notifyPaymentFailed(Tenant tenant) {
        notificationService.notifyAdmins(tenant.getId(), null,
                NotificationContent.of(NotificationType.PAYMENT_FAILED, null, null));
    }

    private void apply(Tenant tenant, Subscription subscription) {
        SubscriptionStatus previous = tenant.getSubscriptionStatus();
        long seats = 0;
        Long periodEnd = null;
        for (SubscriptionItem item : subscription.getItems().getData()) {
            seats += item.getQuantity() == null ? 0 : item.getQuantity();
            periodEnd = item.getCurrentPeriodEnd() != null ? item.getCurrentPeriodEnd() : periodEnd;
        }
        tenant.applySubscription(subscription.getId(), StripeSubscriptionMapper.toStatus(subscription.getStatus()),
                (int) Math.max(seats, 1), periodEnd == null ? null : Instant.ofEpochSecond(periodEnd));
        log.info("Assinatura da empresa {} atualizada: status={}, assentos={}", tenant.getId(),
                tenant.getSubscriptionStatus(), tenant.getSeatLimit());
        if (tenant.isArchived() && tenant.getSubscriptionStatus().grantsAccess()) {
            // Um Checkout aberto antes da exclusão foi pago depois: ninguém paga por uma empresa que vai ser apagada.
            tenant.restore();
            log.info("Empresa {} restaurada: a assinatura foi ativada depois da exclusão", tenant.getId());
        }
        if (previous != SubscriptionStatus.PAST_DUE && tenant.getSubscriptionStatus() == SubscriptionStatus.PAST_DUE) {
            notifyPaymentFailed(tenant);
        }
    }

    /** Webhook não tem JWT: a empresa vem do customer e é vinculada à transação antes da busca (RLS). */
    private Optional<Tenant> findTenant(String customerId) {
        tenantLookup.byStripeCustomer(customerId).ifPresent(tenantScope::bind);
        Optional<Tenant> tenant = customerId == null ? Optional.empty() : tenantRepository.findByStripeCustomerId(customerId);
        if (tenant.isEmpty()) {
            log.warn("Evento Stripe para customer sem empresa vinculada: {}", customerId);
        }
        return tenant;
    }

    /**
     * Desserializa o objeto do evento. Se a versão da API do endpoint for diferente da versão da biblioteca,
     * o deserializador "seguro" retorna vazio; nesse caso tentamos a desserialização tolerante.
     */
    private static StripeObject dataObject(Event event) {
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        return deserializer.getObject().orElseGet(() -> {
            try {
                return deserializer.deserializeUnsafe();
            } catch (EventDataObjectDeserializationException e) {
                throw new IllegalStateException("Não foi possível ler o evento Stripe " + event.getId(), e);
            }
        });
    }
}
