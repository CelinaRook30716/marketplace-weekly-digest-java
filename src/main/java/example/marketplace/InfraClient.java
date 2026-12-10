package example.marketplace;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Small REST client with envelope-first decoding and bounded 429 backoff. */
public final class InfraClient {
    private final HttpClient http = HttpClient.newHttpClient();
    private final String key;
    private final String baseUrl;

    public InfraClient(String key) { this(key, "https://api.infrai.cc"); }
    InfraClient(String key, String baseUrl) { this.key = key; this.baseUrl = baseUrl; }

    public String post(String path, String json) throws IOException, InterruptedException {
        for (int attempt = 0; attempt < 3; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            if (response.statusCode() == 429 && attempt < 2) {
                long wait = response.headers().firstValue("Retry-After").map(Long::parseLong).orElse(1L << attempt);
                Thread.sleep(wait * 1000L);
                continue;
            }
            if (body.contains("\"ok\":false")) throw new IOException("Infrai request rejected: " + body);
            if (response.statusCode() >= 500) throw new IOException("Infrai transport failure: " + response.statusCode());
            return body;
        }
        throw new IOException("retry budget exhausted");
    }
}
