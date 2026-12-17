package kg.lalafo.stay.listing.infrastructure;

import kg.lalafo.stay.listing.domain.Listing;
import kg.lalafo.stay.listing.domain.ListingRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class ListingRepositoryAdapter implements ListingRepository {
    private final ListingJpaRepository jpa;

    ListingRepositoryAdapter(ListingJpaRepository jpa) { this.jpa = jpa; }

    @Override public Listing save(Listing l) {
        return toDomain(jpa.save(new ListingEntity(l.id(), l.title(), l.city(), l.district(), l.address(), l.capacity(),
                l.ownerContact(), l.propertyType(), l.rooms(), l.hasWifi(), l.hasParking(), l.hasAc(), l.condition())));
    }
    @Override public Optional<Listing> findById(UUID id) { return jpa.findById(id).map(this::toDomain); }
    @Override public List<Listing> findAll() { return jpa.findAll().stream().map(this::toDomain).toList(); }

    private Listing toDomain(ListingEntity e) {
        return new Listing(e.getId(), e.getTitle(), e.getCity(), e.getDistrict(), e.getAddress(), e.getCapacity(),
                e.getOwnerContact(), e.getPropertyType(), e.getRooms(), e.isHasWifi(), e.isHasParking(), e.isHasAc(),
                e.getCondition());
    }
}
