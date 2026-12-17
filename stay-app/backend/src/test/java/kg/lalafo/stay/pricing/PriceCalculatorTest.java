package kg.lalafo.stay.pricing;

import kg.lalafo.stay.pricing.domain.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PriceCalculatorTest {
    @Test
    void tooLongStayIsRejected() {
        var policy = new PricingPolicy("KGS", new BigDecimal("3000"), null, null);
        var from = LocalDate.of(2027, 1, 1);
        assertEquals(90, PriceCalculator.quote(policy, from, from.plusDays(90)).breakdown().size());
        assertThrows(IllegalArgumentException.class, () -> PriceCalculator.quote(policy, from, from.plusDays(91)));
    }

    @Test
    void weekendAndSeasonAreApplied() {
        var policy = new PricingPolicy("KGS", new BigDecimal("3000"), new BigDecimal("1.2"),
                List.of(new SeasonRule("summer", LocalDate.of(2027, 7, 1), LocalDate.of(2027, 8, 31), new BigDecimal("1.5"))));
        // 2027-07-02 пятница (лето+выходной), 2027-07-04 воскресенье (лето)
        var q = PriceCalculator.quote(policy, LocalDate.of(2027, 7, 2), LocalDate.of(2027, 7, 5));
        assertEquals(3, q.breakdown().size());
        assertEquals(0, new BigDecimal("5400").compareTo(q.breakdown().get(0).price())); // 3000*1.5*1.2
        assertEquals(0, new BigDecimal("4500").compareTo(q.breakdown().get(2).price())); // 3000*1.5
    }
}
