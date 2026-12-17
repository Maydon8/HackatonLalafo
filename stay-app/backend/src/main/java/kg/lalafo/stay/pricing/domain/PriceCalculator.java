package kg.lalafo.stay.pricing.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Цена ночи = base × (множитель сезона, если есть) × (множитель выходных, если ночь пт/сб).
 * Считаются ночи [checkIn, checkOut).
 */
public final class PriceCalculator {
    public static final int MAX_NIGHTS = 90;

    private PriceCalculator() {}

    public static PriceQuote quote(PricingPolicy p, LocalDate checkIn, LocalDate checkOut) {
        if (!checkOut.isAfter(checkIn)) throw new IllegalArgumentException("checkOut must be after checkIn");
        if (ChronoUnit.DAYS.between(checkIn, checkOut) > MAX_NIGHTS)
            throw new IllegalArgumentException("Максимальный срок — " + MAX_NIGHTS + " ночей");
        List<NightPrice> nights = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (LocalDate d = checkIn; d.isBefore(checkOut); d = d.plusDays(1)) {
            LocalDate night = d;
            BigDecimal price = p.basePrice();
            String reason = "base";
            var season = p.seasons().stream().filter(s -> s.covers(night)).findFirst();
            if (season.isPresent()) {
                price = price.multiply(season.get().multiplier());
                reason = "season:" + season.get().name();
            }
            if (isWeekendNight(d)) {
                price = price.multiply(p.weekendMultiplier());
                reason += "+weekend";
            }
            price = price.setScale(0, RoundingMode.HALF_UP);
            nights.add(new NightPrice(d, price, reason));
            total = total.add(price);
        }
        return new PriceQuote(p.currency(), total, nights);
    }

    static boolean isWeekendNight(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        return w == DayOfWeek.FRIDAY || w == DayOfWeek.SATURDAY;
    }
}
