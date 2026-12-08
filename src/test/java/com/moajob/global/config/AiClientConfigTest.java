package com.moajob.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * 실제 소켓으로 AI 클라이언트가 보내는 요청을 확인한다. MockRestServiceServer는 네트워크를 타지 않아
 * JDK HttpClient의 HTTP/2 업그레이드 헤더를 잡지 못한다.
 */
class AiClientConfigTest {

    private HttpServer server;
    private final AtomicReference<String> upgradeHeader = new AtomicReference<>();
    private final AtomicReference<String> receivedBody = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ai/recommend", exchange -> {
            upgradeHeader.set(exchange.getRequestHeaders().getFirst("Upgrade"));
            receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] res = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, res.length);
            exchange.getResponseBody().write(res);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    // 2026-12-09 EC2: Upgrade: h2c가 붙은 POST는 uvicorn이 본문을 버려 AI가 "Field required"(400)를 줬다.
    @Test
    void AI_서버_요청은_HTTP2_업그레이드_없이_본문을_그대로_보낸다() {
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        RestClient client = new AiClientConfig().aiRestClient(
                new AiServerProperties(baseUrl, Duration.ofSeconds(3), Duration.ofSeconds(5)));

        client.post()
                .uri("/ai/recommend")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("limit", 1))
                .retrieve()
                .toBodilessEntity();

        assertThat(upgradeHeader.get()).isNull();
        assertThat(receivedBody.get()).isEqualTo("{\"limit\":1}");
    }
}
