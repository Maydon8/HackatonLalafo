package kg.lalafo.stay.pricing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Сезон: даты from..to включительно, множитель к базовой цене. */
public record SeasonRule(String name, LocalDate from, LocalDate to, BigDecimal multiplier) {
    public SeasonRule {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("season name is required");
        if (from == null || to == null || to.isBefore(from)) throw new IllegalArgumentException("season dates are invalid");
        if (multiplier == null || multiplier.signum() <= 0) throw new IllegalArgumentException("season multiplier must be > 0");
    }

    public boolean covers(LocalDate d) { return !d.isBefore(from) && !d.isAfter(to); }
}
