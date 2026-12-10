package example.marketplace;

import java.util.List;

public record DigestDecision(String subject, List<String> sellerIds, int buyerUpdateCount) {
    public boolean shouldSend() { return buyerUpdateCount > 0 && !sellerIds.isEmpty(); }
}
