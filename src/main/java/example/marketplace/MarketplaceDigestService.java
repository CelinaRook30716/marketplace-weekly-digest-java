package example.marketplace;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/** Spring-style service boundary: cron callback hands work to a queue, then a worker builds the digest. */
public final class MarketplaceDigestService {
    private static final String QUEUE = "marketplace-digest";
    private final InfraClient infra;
    public MarketplaceDigestService(InfraClient infra) { this.infra = infra; }

    public String schedule(String callbackUrl) throws IOException, InterruptedException {
        String body = "{\"cron_expr\":\"0 9 * * 1\",\"task\":\"" + escape(callbackUrl) + "\"}";
        return infra.post("/v1/cron/create", body);
    }

    public String publishBuyerUpdates(String digestId, List<String> sellerIds, int buyerUpdates)
            throws IOException, InterruptedException {
        DigestDecision decision = new DigestDecision("Marketplace weekly digest", sellerIds, buyerUpdates);
        if (!decision.shouldSend()) return "skipped";
        String payload = "{\"digest_id\":\"" + escape(digestId) + "\",\"seller_ids\":["
                + sellerIds.stream().map(MarketplaceDigestService::quote).collect(Collectors.joining(","))
                + "],\"buyer_updates\":" + buyerUpdates + "}";
        return infra.post("/v1/queue/publish", "{\"queue\":" + quote(QUEUE) + ",\"payload\":" + quote(payload) + "}");
    }

    public String consume(int maxMessages, int visibilityTimeout) throws IOException, InterruptedException {
        return infra.post("/v1/queue/consume", "{\"queue\":" + quote(QUEUE) + ",\"max_messages\":" + maxMessages
                + ",\"visibility_timeout\":" + visibilityTimeout + "}");
    }

    public String ack(String messageId) throws IOException, InterruptedException {
        return infra.post("/v1/queue/ack", "{\"queue\":" + quote(QUEUE) + ",\"message_id\":\"" + escape(messageId) + "\"}");
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' || c == '"') escaped.append('\\').append(c);
            else if (c < 0x20) escaped.append(String.format("\\u%04x", (int) c));
            else escaped.append(c);
        }
        return escaped.toString();
    }
    private static String quote(String value) { return "\"" + escape(value) + "\""; }
}
