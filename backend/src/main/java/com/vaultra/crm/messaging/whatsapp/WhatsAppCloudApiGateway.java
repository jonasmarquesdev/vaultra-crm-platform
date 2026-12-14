package com.vaultra.crm.messaging.whatsapp;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.vaultra.crm.config.AppProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.List;

/**
 * Envio pela WhatsApp Business Cloud API: {@code POST /{versão}/{phone-number-id}/messages}.
 * Lembrete de regra da Meta: texto livre só é aceito até 24h após a última mensagem do cliente; fora dessa
 * janela é obrigatório usar um template aprovado.
 */
@Component
public class WhatsAppCloudApiGateway implements WhatsAppGateway {

    private final RestClient restClient;

    public WhatsAppCloudApiGateway(RestClient.Builder builder, AppProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = builder
                .baseUrl(properties.whatsapp().graphApiBaseUrl() + "/" + properties.whatsapp().graphApiVersion())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public String sendText(ChannelCredentials channel, String to, String body) {
        return send(channel, new SendRequest(to, "text", new Text(body), null));
    }

    @Override
    public String sendTemplate(ChannelCredentials channel, String to, String templateName, String languageCode) {
        return send(channel, new SendRequest(to, "template", null,
                new Template(templateName, new Language(languageCode))));
    }

    private String send(ChannelCredentials channel, SendRequest request) {
        try {
            SendResponse response = restClient.post()
                    .uri("/{phoneNumberId}/messages", channel.phoneNumberId())
                    .headers(headers -> headers.setBearerAuth(channel.accessToken()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(SendResponse.class);
            if (response == null || response.messages() == null || response.messages().isEmpty()) {
                throw new WhatsAppSendException("Resposta da Cloud API sem id de mensagem", null);
            }
            return response.messages().getFirst().id();
        } catch (RestClientResponseException e) {
            throw new WhatsAppSendException("Cloud API respondeu " + e.getStatusCode().value() + ": "
                    + e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            throw new WhatsAppSendException("Falha de comunicação com a Cloud API: " + e.getMessage(), e);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record SendRequest(String to, String type, Text text, Template template) {

        @JsonProperty("messaging_product")
        public String messagingProduct() {
            return "whatsapp";
        }

        @JsonProperty("recipient_type")
        public String recipientType() {
            return "individual";
        }
    }

    record Text(String body) {
    }

    record Template(String name, Language language) {
    }

    record Language(String code) {
    }

    record SendResponse(List<MessageId> messages) {
    }

    record MessageId(String id) {
    }
}
