package com.vaultra.crm.messaging.whatsapp;

/**
 * Porta de saída para envio de mensagens. O domínio de conversas depende só desta interface; a implementação
 * real usa a WhatsApp Cloud API ({@link WhatsAppCloudApiGateway}) e pode ser trocada sem afetar os serviços.
 */
public interface WhatsAppGateway {

    /** @return o id da mensagem na Meta ({@code wamid...}), usado para casar os status de entrega/leitura. */
    String sendText(ChannelCredentials channel, String to, String body);

    String sendTemplate(ChannelCredentials channel, String to, String templateName, String languageCode);

    record ChannelCredentials(String phoneNumberId, String accessToken) {
    }
}
