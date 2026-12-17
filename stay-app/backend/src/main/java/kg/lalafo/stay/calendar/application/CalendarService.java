package kg.lalafo.stay.calendar.application;

import kg.lalafo.stay.calendar.domain.*;
import kg.lalafo.stay.listing.application.ListingService;
import kg.lalafo.stay.shared.Today;
import kg.lalafo.stay.shared.ApiExceptionHandler.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class CalendarService {
    private final CalendarRepository repo;

    private static final int MAX_BLOCK_DAYS = 366;

    private final ListingService listings;

    public CalendarService(CalendarRepository repo, ListingService listings) {
        this.repo = repo; this.listings = listings;
    }

    public List<DateBlock> list(UUID listingId, LocalDate from, LocalDate to) {
        return repo.findOverlapping(listingId, from, to);
    }

    /** Блоки, мешающие заезду [checkIn, checkOut). */
    public List<DateBlock> conflicts(UUID listingId, LocalDate checkIn, LocalDate checkOut) {
        return repo.findOverlapping(listingId, checkIn, checkOut);
    }

    @Transactional
    public DateBlock block(UUID listingId, LocalDate start, LocalDate end, BlockType type, String note) {
        listings.get(listingId); // 404, если объявления нет
        if (!end.isAfter(start)) throw new IllegalArgumentException("Дата выезда должна быть позже даты заезда");
        if (!end.isAfter(Today.get())) throw new IllegalArgumentException("Эти даты уже прошли");
        if (ChronoUnit.DAYS.between(start, end) > MAX_BLOCK_DAYS)
            throw new IllegalArgumentException("Максимальный срок блока — " + MAX_BLOCK_DAYS + " дней");
        if (!repo.findOverlapping(listingId, start, end).isEmpty())
            throw new ConflictException("Даты пересекаются с существующей бронью/блоком");
        return repo.save(new DateBlock(UUID.randomUUID(), listingId, start, end, type, note));
    }

    public void unblock(UUID listingId, UUID blockId) { repo.delete(listingId, blockId); }
}
