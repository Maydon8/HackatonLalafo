package kg.lalafo.stay.listing.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ListingRepository {
    Listing save(Listing listing);
    Optional<Listing> findById(UUID id);
    List<Listing> findAll();
}
