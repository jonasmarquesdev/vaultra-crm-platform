package com.vaultra.crm.integration.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.MissingNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Cliente HTTP mínimo para os testes: chamadas reais à API em porta aleatória, sem lançar exceção em 4xx/5xx.
 */
public final class Api {

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String baseUrl;
    private final ObjectMapper mapper;

    public Api(int port, ObjectMapper mapper) {
        this.baseUrl = "http://localhost:" + port;
        this.mapper = mapper;
    }

    public Response get(String path, String token) {
        return send("GET", path, token, null, Map.of());
    }

    public Response post(String path, Object body, String token) {
        return send("POST", path, token, toJson(body), Map.of());
    }

    public Response put(String path, Object body, String token) {
        return send("PUT", path, token, toJson(body), Map.of());
    }

    public Response patch(String path, Object body, String token) {
        return send("PATCH", path, token, toJson(body), Map.of());
    }

    public Response delete(String path, String token) {
        return send("DELETE", path, token, null, Map.of());
    }

    /** Envia o corpo exatamente como recebido (necessário para webhooks assinados). */
    public Response postRaw(String path, String rawBody, Map<String, String> headers) {
        return send("POST", path, null, rawBody, headers);
    }

    public HttpClient httpClient() {
        return client;
    }

    public URI uri(String path) {
        return URI.create(baseUrl + path);
    }

    private Response send(String method, String path, String token, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path)).timeout(Duration.ofSeconds(20));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.header("Content-Type", "application/json");
        }
        headers.forEach(builder::header);
        builder.method(method, body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode json = response.body() == null || response.body().isBlank()
                    ? MissingNode.getInstance()
                    : mapper.readTree(response.body());
            return new Response(response.statusCode(), json);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private String toJson(Object body) {
        if (body == null) {
            return null;
        }
        try {
            return mapper.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(e);
        }
    }

    public record Response(int status, JsonNode body) {

        public String text(String field) {
            return body.path(field).asText(null);
        }

        @Override
        public String toString() {
            return status + " " + body;
        }
    }
}
