package kg.lalafo.stay.booking.api;

import kg.lalafo.stay.booking.application.QuoteService;
import kg.lalafo.stay.booking.application.QuoteService.Quote;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/listings/{id}/quote")
public class QuoteController {
    private final QuoteService service;

    public QuoteController(QuoteService service) { this.service = service; }

    @GetMapping
    public Quote quote(@PathVariable UUID id,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return service.quote(id, checkIn, checkOut);
    }
}
