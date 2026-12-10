package example.marketplace;

import java.util.List;

public final class MarketplaceDigestApplication {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("Set INFRAI_API_KEY");
        MarketplaceDigestService service = new MarketplaceDigestService(new InfraClient(key));
        String callback = System.getenv().getOrDefault("DIGEST_CALLBACK_URL", "https://example.test/marketplace/digest");
        System.out.println("scheduled=" + service.schedule(callback));
        System.out.println("published=" + service.publishBuyerUpdates("weekly-2026-09-07", List.of("seller-17", "seller-42"), 3));
    }
}
