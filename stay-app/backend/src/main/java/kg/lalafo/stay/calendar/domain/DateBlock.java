package kg.lalafo.stay.calendar.domain;

import java.time.LocalDate;
import java.util.UUID;

/** Занятый период [startDate, endDate) — endDate это день выезда. */
public record DateBlock(UUID id, UUID listingId, LocalDate startDate, LocalDate endDate, BlockType type, String note) {
    public DateBlock {
        if (!endDate.isAfter(startDate)) throw new IllegalArgumentException("endDate must be after startDate");
    }

    public boolean overlaps(LocalDate from, LocalDate to) {
        return startDate.isBefore(to) && from.isBefore(endDate);
    }
}
