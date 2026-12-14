package com.vaultra.crm.integration.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Servidor HTTP local que imita {@code POST /{versão}/{phone-number-id}/messages} da WhatsApp Cloud API.
 * Números cujo {@code phone_number_id} começa com {@value #FAILING_PREFIX} respondem 401 (token inválido).
 */
public final class FakeWhatsAppCloudApi {

    public static final String FAILING_PREFIX = "fail";

    private static final ConcurrentLinkedQueue<RecordedRequest> REQUESTS = new ConcurrentLinkedQueue<>();
    private static final HttpServer SERVER = start();

    private FakeWhatsAppCloudApi() {
    }

    public static String baseUrl() {
        return "http://localhost:" + SERVER.getAddress().getPort();
    }

    /** Requisições recebidas para um número específico (evita interferência entre testes). */
    public static List<RecordedRequest> requestsFor(String phoneNumberId) {
        return REQUESTS.stream().filter(request -> request.path().contains("/" + phoneNumberId + "/")).toList();
    }

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", FakeWhatsAppCloudApi::handle);
            server.start();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        REQUESTS.add(new RecordedRequest(exchange.getRequestMethod(), path,
                exchange.getRequestHeaders().getFirst("Authorization"), body));

        String[] segments = path.split("/");
        boolean failing = segments.length > 2 && segments[2].startsWith(FAILING_PREFIX);
        int status = failing ? 401 : 200;
        String response = failing
                ? "{\"error\":{\"message\":\"Invalid OAuth access token\",\"type\":\"OAuthException\",\"code\":190}}"
                : "{\"messaging_product\":\"whatsapp\",\"messages\":[{\"id\":\"wamid.FAKE-" + UUID.randomUUID() + "\"}]}";

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    public record RecordedRequest(String method, String path, String authorization, String body) {
    }
}
