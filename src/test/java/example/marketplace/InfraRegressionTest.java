package example.marketplace;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class InfraRegressionTest {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicInteger requests = new AtomicInteger();
        AtomicReference<String> captured = new AtomicReference<>();
        server.createContext("/retry", exchange -> {
            int status = requests.incrementAndGet() < 3 ? 429 : 200;
            byte[] body = (status == 429 ? "{\"ok\":false}" : "{\"ok\":true}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Retry-After", "0");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/reject", exchange -> {
            requests.incrementAndGet();
            byte[] body = "{\"ok\":false}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Retry-After", "0");
            exchange.sendResponseHeaders(429, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/v1/queue/publish", exchange -> {
            captured.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            InfraClient client = new InfraClient("test", "http://127.0.0.1:" + server.getAddress().getPort());
            if (!client.post("/retry", "{}").equals("{\"ok\":true}") || requests.get() != 3)
                throw new AssertionError("429 rejection must retry");
            requests.set(0);
            try {
                client.post("/reject", "{}");
                throw new AssertionError("exhausted retries must reject");
            } catch (IOException expected) {
                if (requests.get() != 3) throw new AssertionError("retry budget mismatch");
            }
            MarketplaceDigestService service = new MarketplaceDigestService(client);
            service.publishBuyerUpdates("d\n", List.of("s\"\\\t"), 1);
            String expected = "{\"queue\":\"marketplace-digest\",\"payload\":\"{\\\"digest_id\\\":\\\"d\\\\u000a\\\",\\\"seller_ids\\\":[\\\"s\\\\\\\"\\\\\\\\\\\\u0009\\\"],\\\"buyer_updates\\\":1}\"}";
            if (!expected.equals(captured.get())) throw new AssertionError("nested JSON mismatch: " + captured.get());
            StringBuilder controls = new StringBuilder();
            for (char c = 0; c < 32; c++) controls.append(c);
            service.publishBuyerUpdates(controls.toString(), List.of(controls.toString()), 1);
            for (int c = 0; c < 32; c++) {
                if (!captured.get().contains(String.format("\\\\u%04x", c)))
                    throw new AssertionError("missing escaped control " + c);
            }
            System.out.println("InfraRegressionTest passed");
        } finally {
            server.stop(0);
        }
    }
}
