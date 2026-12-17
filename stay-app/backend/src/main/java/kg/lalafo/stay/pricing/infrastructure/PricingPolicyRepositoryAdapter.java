package kg.lalafo.stay.pricing.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import kg.lalafo.stay.pricing.domain.PricingPolicy;
import kg.lalafo.stay.pricing.domain.PricingPolicyRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class PricingPolicyRepositoryAdapter implements PricingPolicyRepository {
    private final PricingJpaRepository jpa;
    private final ObjectMapper mapper;

    PricingPolicyRepositoryAdapter(PricingJpaRepository jpa, ObjectMapper mapper) {
        this.jpa = jpa; this.mapper = mapper;
    }

    @Override public void save(UUID listingId, PricingPolicy policy) {
        try {
            jpa.save(new PricingPolicyEntity(listingId, mapper.writeValueAsString(policy)));
        } catch (JsonProcessingException e) { throw new IllegalStateException(e); }
    }

    @Override public Optional<PricingPolicy> find(UUID listingId) {
        return jpa.findById(listingId).map(e -> {
            try { return mapper.readValue(e.getPolicyJson(), PricingPolicy.class); }
            catch (JsonProcessingException ex) { throw new IllegalStateException(ex); }
        });
    }
}
