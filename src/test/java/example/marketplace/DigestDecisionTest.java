package example.marketplace;

import java.util.List;

public final class DigestDecisionTest {
    public static void main(String[] args) {
        DigestDecision ready = new DigestDecision("weekly", List.of("seller-17"), 2);
        DigestDecision empty = new DigestDecision("weekly", List.of("seller-17"), 0);
        if (!ready.shouldSend() || empty.shouldSend()) throw new AssertionError("digest decision mismatch");
        System.out.println("DigestDecisionTest passed");
    }
}
