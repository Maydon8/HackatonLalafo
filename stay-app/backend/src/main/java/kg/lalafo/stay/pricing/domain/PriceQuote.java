package kg.lalafo.stay.pricing.domain;

import java.math.BigDecimal;
import java.util.List;

public record PriceQuote(String currency, BigDecimal total, List<NightPrice> breakdown) {}
