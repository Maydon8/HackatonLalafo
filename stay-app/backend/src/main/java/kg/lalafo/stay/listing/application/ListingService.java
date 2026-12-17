package kg.lalafo.stay.listing.application;

import kg.lalafo.stay.listing.domain.Catalog;
import kg.lalafo.stay.listing.domain.Listing;
import kg.lalafo.stay.listing.domain.ListingDraft;
import kg.lalafo.stay.listing.domain.ListingRepository;
import kg.lalafo.stay.shared.ApiExceptionHandler.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ListingService {
    private final ListingRepository repo;

    public ListingService(ListingRepository repo) { this.repo = repo; }

    public Listing create(ListingDraft d) {
        Catalog.validate(d.city(), d.district(), d.propertyType(), d.condition());
        return repo.save(new Listing(UUID.randomUUID(), d.title(), d.city(), d.district(), d.address(), d.capacity(),
                d.ownerContact(), d.propertyType(), d.rooms(), d.hasWifi(), d.hasParking(), d.hasAc(), d.condition()));
    }

    public Listing get(UUID id) {
        return repo.findById(id).orElseThrow(() -> new NotFoundException("Listing not found: " + id));
    }

    public List<Listing> list() { return repo.findAll(); }
}
