package kg.lalafo.stay.ml.application;

import kg.lalafo.stay.calendar.application.CalendarService;
import kg.lalafo.stay.calendar.domain.DateBlock;
import kg.lalafo.stay.listing.application.ListingService;
import kg.lalafo.stay.listing.domain.Listing;
import kg.lalafo.stay.ml.domain.*;
import kg.lalafo.stay.pricing.application.PricingService;
import kg.lalafo.stay.shared.Today;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Рекомендация цены за ночь. Это ПОДСКАЗКА хозяину: стоимость бронирования по-прежнему считает
 * модуль pricing по правилам хозяина, ML на неё не влияет.
 */
@Service
public class PriceRecommendationService {
    public static final String DISCLAIMER =
            "Демонстрационная рекомендация: модель обучена на синтетических данных, не на реальном рынке.";
    static final int WINDOW_DAYS = 30;   // загрузка считается по окну ±15 дней вокруг даты
    static final int MIN_PEERS = 3;      // меньше соседей — медиана ненадёжна, ML возьмёт среднее по городу
    static final int MAX_DAYS_AHEAD = 730;

    public record Recommendation(LocalDate date, BigDecimal suggestedPrice, String currency, String period,
                                 BigDecimal currentBasePrice, double occupancy, BigDecimal nearbyMedianPrice,
                                 String nearbySource, int peersCount, List<String> warnings, String model,
                                 String disclaimer) {}

    private final ListingService listings;
    private final PricingService pricing;
    private final CalendarService calendar;
    private final PriceAdvisor advisor;

    public PriceRecommendationService(ListingService listings, PricingService pricing,
                                      CalendarService calendar, PriceAdvisor advisor) {
        this.listings = listings; this.pricing = pricing; this.calendar = calendar; this.advisor = advisor;
    }

    public Recommendation recommend(UUID listingId, LocalDate date) {
        if (date == null) throw new IllegalArgumentException("Укажите дату");
        LocalDate today = Today.get();
        if (date.isBefore(today)) throw new IllegalArgumentException("Дата уже прошла");
        if (date.isAfter(today.plusDays(MAX_DAYS_AHEAD))) throw new IllegalArgumentException("Слишком далёкая дата");

        Listing l = listings.get(listingId);
        double occupancy = occupancy(listingId, date);
        List<BigDecimal> peerPrices = peerBasePrices(l);
        BigDecimal nearby = peerPrices.size() >= MIN_PEERS ? median(peerPrices) : null;

        PriceAdvice advice = advisor.advise(new PriceFeatures(l.city(), l.district(), l.propertyType(), l.rooms(),
                l.capacity(), l.hasWifi(), l.hasParking(), l.hasAc(), l.condition(), date, occupancy, nearby));

        Object used = advice.inputsUsed().get("nearby_median_price");
        BigDecimal nearbyUsed = used instanceof Number n ? BigDecimal.valueOf(n.doubleValue()).setScale(0, RoundingMode.HALF_UP) : nearby;
        Object source = advice.inputsUsed().get("nearby_source");
        BigDecimal current = pricing.find(listingId).map(p -> p.basePrice()).orElse(null);
        return new Recommendation(date, advice.suggestedPrice(), advice.currency(), advice.period(), current, occupancy,
                nearbyUsed, source == null ? (nearby == null ? "city_default" : "provided") : source.toString(),
                peerPrices.size(), advice.warnings(), advice.modelName() + " v" + advice.modelVersion(), DISCLAIMER);
    }

    /** Доля занятых ночей в окне ±15 дней вокруг даты (0..1). */
    double occupancy(UUID listingId, LocalDate date) {
        LocalDate from = date.minusDays(WINDOW_DAYS / 2);
        LocalDate to = from.plusDays(WINDOW_DAYS);
        long busy = 0;
        for (DateBlock b : calendar.list(listingId, from, to)) {
            LocalDate s = b.startDate().isBefore(from) ? from : b.startDate();
            LocalDate e = b.endDate().isAfter(to) ? to : b.endDate();
            busy += Math.max(0, ChronoUnit.DAYS.between(s, e));
        }
        return Math.min(1.0, busy / (double) WINDOW_DAYS);
    }

    /** Базовые цены других объявлений того же города и района (так же считался признак при обучении). */
    List<BigDecimal> peerBasePrices(Listing self) {
        List<BigDecimal> prices = new ArrayList<>();
        for (Listing o : listings.list()) {
            if (o.id().equals(self.id()) || !o.city().equals(self.city()) || !o.district().equals(self.district())) continue;
            pricing.find(o.id()).ifPresent(p -> prices.add(p.basePrice()));
        }
        return prices;
    }

    static BigDecimal median(List<BigDecimal> values) {
        List<BigDecimal> s = values.stream().sorted().toList();
        int n = s.size();
        BigDecimal m = n % 2 == 1 ? s.get(n / 2) : s.get(n / 2 - 1).add(s.get(n / 2)).divide(BigDecimal.valueOf(2));
        return m.setScale(0, RoundingMode.HALF_UP);
    }
}
