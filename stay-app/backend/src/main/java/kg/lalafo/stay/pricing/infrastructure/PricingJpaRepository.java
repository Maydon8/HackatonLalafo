package kg.lalafo.stay.pricing.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

interface PricingJpaRepository extends JpaRepository<PricingPolicyEntity, UUID> {}
