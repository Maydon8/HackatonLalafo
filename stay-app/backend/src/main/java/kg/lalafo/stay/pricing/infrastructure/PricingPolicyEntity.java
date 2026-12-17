package kg.lalafo.stay.pricing.infrastructure;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "pricing_policy")
public class PricingPolicyEntity {
    @Id @Column(name = "listing_id") private UUID listingId;
    @Column(name = "policy_json", columnDefinition = "text") private String policyJson;

    protected PricingPolicyEntity() {}
    public PricingPolicyEntity(UUID listingId, String policyJson) { this.listingId = listingId; this.policyJson = policyJson; }

    public UUID getListingId() { return listingId; }
    public String getPolicyJson() { return policyJson; }
}
