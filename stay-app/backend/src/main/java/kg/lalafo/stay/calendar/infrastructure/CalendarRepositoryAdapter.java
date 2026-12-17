package kg.lalafo.stay.calendar.infrastructure;

import kg.lalafo.stay.calendar.domain.CalendarRepository;
import kg.lalafo.stay.calendar.domain.DateBlock;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
class CalendarRepositoryAdapter implements CalendarRepository {
    private final DateBlockJpaRepository jpa;

    CalendarRepositoryAdapter(DateBlockJpaRepository jpa) { this.jpa = jpa; }

    @Override public DateBlock save(DateBlock b) {
        return toDomain(jpa.save(new DateBlockEntity(b.id(), b.listingId(), b.startDate(), b.endDate(), b.type(), b.note())));
    }

    @Override @Transactional public void delete(UUID listingId, UUID blockId) { jpa.deleteByIdAndListingId(blockId, listingId); }

    @Override public List<DateBlock> findOverlapping(UUID listingId, LocalDate from, LocalDate to) {
        return jpa.findOverlapping(listingId, from, to).stream().map(this::toDomain).toList();
    }

    private DateBlock toDomain(DateBlockEntity e) {
        return new DateBlock(e.getId(), e.getListingId(), e.getStartDate(), e.getEndDate(), e.getType(), e.getNote());
    }
}
