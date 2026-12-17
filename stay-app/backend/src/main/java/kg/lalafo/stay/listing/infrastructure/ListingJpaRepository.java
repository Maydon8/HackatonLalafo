package kg.lalafo.stay.listing.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

interface ListingJpaRepository extends JpaRepository<ListingEntity, UUID> {}
