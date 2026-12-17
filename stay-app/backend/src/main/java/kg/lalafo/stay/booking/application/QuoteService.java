package kg.lalafo.stay.booking.application;

import kg.lalafo.stay.calendar.application.CalendarService;
import kg.lalafo.stay.calendar.domain.DateBlock;
import kg.lalafo.stay.listing.application.ListingService;
import kg.lalafo.stay.pricing.application.PricingService;
import kg.lalafo.stay.pricing.domain.NightPrice;
import kg.lalafo.stay.pricing.domain.PriceQuote;
import kg.lalafo.stay.shared.Today;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Главный сценарий гостя: свободно ли на даты и сколько это стоит. */
@Service
public class QuoteService {
    public record Quote(boolean available, int nights, String currency, BigDecimal total,
                        List<NightPrice> breakdown, List<LocalDate> conflictingDates) {}

    private final ListingService listings;
    private final CalendarService calendar;
    private final PricingService pricing;

    public QuoteService(ListingService listings, CalendarService calendar, PricingService pricing) {
        this.listings = listings; this.calendar = calendar; this.pricing = pricing;
    }

    public Quote quote(UUID listingId, LocalDate checkIn, LocalDate checkOut) {
        listings.get(listingId); // 404, если объявления нет
        if (checkIn.isBefore(Today.get())) throw new IllegalArgumentException("Дата заезда уже прошла");
        PriceQuote price = pricing.quote(listingId, checkIn, checkOut);
        List<DateBlock> conflicts = calendar.conflicts(listingId, checkIn, checkOut);
        List<LocalDate> busy = checkIn.datesUntil(checkOut)
                .filter(d -> conflicts.stream().anyMatch(b -> b.overlaps(d, d.plusDays(1))))
                .toList();
        return new Quote(busy.isEmpty(), price.breakdown().size(), price.currency(),
                price.total(), price.breakdown(), busy);
    }
}
