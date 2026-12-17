package kg.lalafo.stay.ml;

import kg.lalafo.stay.calendar.application.CalendarService;
import kg.lalafo.stay.calendar.domain.BlockType;
import kg.lalafo.stay.calendar.domain.CalendarRepository;
import kg.lalafo.stay.calendar.domain.DateBlock;
import kg.lalafo.stay.listing.application.ListingService;
import kg.lalafo.stay.listing.domain.Listing;
import kg.lalafo.stay.listing.domain.ListingRepository;
import kg.lalafo.stay.ml.application.PriceRecommendationService;
import kg.lalafo.stay.ml.domain.*;
import kg.lalafo.stay.pricing.application.PricingService;
import kg.lalafo.stay.pricing.domain.PricingPolicy;
import kg.lalafo.stay.pricing.domain.PricingPolicyRepository;
import kg.lalafo.stay.shared.Today;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Без Spring и без моков: реальные сервисы поверх in-memory репозиториев. */
class PriceRecommendationServiceTest {
    final Map<UUID, Listing> listingStore = new LinkedHashMap<>();
    final Map<UUID, PricingPolicy> pricingStore = new HashMap<>();
    final List<DateBlock> blocks = new ArrayList<>();
    final PriceFeatures[] seen = new PriceFeatures[1];

    final ListingRepository listingRepo = new ListingRepository() {
        public Listing save(Listing l) { listingStore.put(l.id(), l); return l; }
        public Optional<Listing> findById(UUID id) { return Optional.ofNullable(listingStore.get(id)); }
        public List<Listing> findAll() { return new ArrayList<>(listingStore.values()); }
    };
    final PricingPolicyRepository pricingRepo = new PricingPolicyRepository() {
        public void save(UUID id, PricingPolicy p) { pricingStore.put(id, p); }
        public Optional<PricingPolicy> find(UUID id) { return Optional.ofNullable(pricingStore.get(id)); }
    };
    final CalendarRepository calendarRepo = new CalendarRepository() {
        public DateBlock save(DateBlock b) { blocks.add(b); return b; }
        public void delete(UUID l, UUID b) { blocks.removeIf(x -> x.id().equals(b)); }
        public List<DateBlock> findOverlapping(UUID l, LocalDate from, LocalDate to) {
            return blocks.stream().filter(b -> b.listingId().equals(l) && b.overlaps(from, to)).toList();
        }
    };
    final ListingService listings = new ListingService(listingRepo);
    final PricingService pricing = new PricingService(pricingRepo, listings);
    final CalendarService calendar = new CalendarService(calendarRepo, listings);
    final PriceAdvisor advisor = f -> {
        seen[0] = f;
        return new PriceAdvice(new BigDecimal("4000"), "KGS", "per_night", "m", "1", Map.of(), List.of());
    };
    final PriceRecommendationService service = new PriceRecommendationService(listings, pricing, calendar, advisor);

    Listing add(String city, String district, Integer base) {
        Listing l = new Listing(UUID.randomUUID(), "t", city, district, null, 2, null, "Apartment", 2, true, false, true, "Good");
        listingStore.put(l.id(), l);
        if (base != null) pricingStore.put(l.id(), new PricingPolicy("KGS", new BigDecimal(base), null, null));
        return l;
    }

    @Test
    void usesMedianOfPeersInSameDistrictOnly() {
        Listing me = add("Bishkek", "Center", 3500);
        add("Bishkek", "Center", 2000); add("Bishkek", "Center", 3000); add("Bishkek", "Center", 9000);
        add("Bishkek", "South", 100000); add("Osh", "Center", 100000);

        var r = service.recommend(me.id(), Today.get().plusDays(5));
        assertEquals(0, new BigDecimal("3000").compareTo(seen[0].nearbyMedianPrice()));
        assertEquals(3, r.peersCount());
        assertEquals(0, new BigDecimal("3500").compareTo(r.currentBasePrice()));
    }

    @Test
    void tooFewPeersSendsNullSoMlUsesCityDefault() {
        Listing me = add("Bishkek", "Center", null);
        add("Bishkek", "Center", 2000);

        var r = service.recommend(me.id(), Today.get().plusDays(1));
        assertNull(seen[0].nearbyMedianPrice());
        assertEquals("city_default", r.nearbySource());
        assertNull(r.currentBasePrice());
    }

    @Test
    void occupancyIsShareOfBusyNightsInWindow() {
        Listing me = add("Bishkek", "Center", null);
        var date = Today.get().plusDays(20);
        calendar.block(me.id(), date, date.plusDays(6), BlockType.BOOKED, null); // 6 ночей из окна в 30
        service.recommend(me.id(), date);
        assertEquals(0.2, seen[0].occupancy(), 1e-9);
    }

    @Test
    void pastAndFarDatesAreRejected() {
        UUID id = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> service.recommend(id, Today.get().minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> service.recommend(id, Today.get().plusDays(800)));
        assertThrows(IllegalArgumentException.class, () -> service.recommend(id, null));
    }
}
