package com.vaultra.crm.messaging.whatsapp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vaultra.crm.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * Endpoint único do app da Meta para todas as empresas (a empresa é identificada pelo phone_number_id).
 */
@RestController
@RequestMapping("/api/webhooks/whatsapp")
public class WhatsAppWebhookController {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppWebhookController.class);

    private final WhatsAppWebhookService webhookService;
    private final WhatsAppSignatureVerifier signatureVerifier;
    private final ObjectMapper objectMapper;
    private final String verifyToken;

    public WhatsAppWebhookController(WhatsAppWebhookService webhookService, WhatsAppSignatureVerifier signatureVerifier,
                                     ObjectMapper objectMapper, AppProperties properties) {
        this.webhookService = webhookService;
        this.signatureVerifier = signatureVerifier;
        this.objectMapper = objectMapper;
        this.verifyToken = properties.whatsapp().verifyToken();
    }

    /** Verificação feita pela Meta ao cadastrar a URL do webhook. */
    @GetMapping
    public ResponseEntity<String> verify(@RequestParam(name = "hub.mode", required = false) String mode,
                                         @RequestParam(name = "hub.verify_token", required = false) String token,
                                         @RequestParam(name = "hub.challenge", required = false) String challenge) {
        if ("subscribe".equals(mode) && verifyToken != null && !verifyToken.isBlank() && verifyToken.equals(token)) {
            return ResponseEntity.ok(challenge);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @PostMapping
    public ResponseEntity<Void> receive(@RequestBody byte[] rawBody,
                                        @RequestHeader(name = "X-Hub-Signature-256", required = false) String signature) {
        if (!signatureVerifier.isValid(rawBody, signature)) {
            log.warn("Webhook do WhatsApp com assinatura inválida descartado");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        WhatsAppWebhookPayload payload;
        try {
            payload = objectMapper.readValue(rawBody, WhatsAppWebhookPayload.class);
        } catch (IOException e) {
            log.warn("Payload de webhook do WhatsApp inválido: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        }
        webhookService.process(payload);
        return ResponseEntity.ok().build();
    }
}
