package kg.lalafo.stay.pricing.domain;

import java.util.Optional;
import java.util.UUID;

public interface PricingPolicyRepository {
    void save(UUID listingId, PricingPolicy policy);
    Optional<PricingPolicy> find(UUID listingId);
}
