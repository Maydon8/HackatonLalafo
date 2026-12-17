package kg.lalafo.stay.calendar.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface CalendarRepository {
    DateBlock save(DateBlock block);
    void delete(UUID listingId, UUID blockId);
    /** Блоки, пересекающиеся с [from, to). */
    List<DateBlock> findOverlapping(UUID listingId, LocalDate from, LocalDate to);
}
