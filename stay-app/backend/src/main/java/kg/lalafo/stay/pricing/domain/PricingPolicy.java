package kg.lalafo.stay.pricing.domain;

import java.math.BigDecimal;
import java.util.List;

public record PricingPolicy(String currency, BigDecimal basePrice, BigDecimal weekendMultiplier, List<SeasonRule> seasons) {
    public PricingPolicy {
        if (basePrice == null || basePrice.signum() <= 0) throw new IllegalArgumentException("basePrice must be > 0");
        if (weekendMultiplier == null) weekendMultiplier = BigDecimal.ONE;
        if (weekendMultiplier.signum() <= 0) throw new IllegalArgumentException("weekendMultiplier must be > 0");
        if (currency == null || currency.isBlank()) currency = "KGS";
        seasons = seasons == null ? List.of() : List.copyOf(seasons);
    }
}
