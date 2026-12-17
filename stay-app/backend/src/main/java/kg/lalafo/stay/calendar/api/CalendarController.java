package kg.lalafo.stay.calendar.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kg.lalafo.stay.calendar.application.CalendarService;
import kg.lalafo.stay.calendar.domain.BlockType;
import kg.lalafo.stay.calendar.domain.DateBlock;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import kg.lalafo.stay.shared.OwnerAuthorization;

@RestController
@RequestMapping("/api/listings/{id}/calendar")
public class CalendarController {
    private final CalendarService service;
    private final OwnerAuthorization authorization;

    public CalendarController(CalendarService service, OwnerAuthorization authorization) { this.service = service; this.authorization = authorization; }

    public record CreateBlock(@NotNull LocalDate startDate, @NotNull LocalDate endDate, @NotNull BlockType type, @Size(max = 300) String note) {}

    @GetMapping
    public List<DateBlock> list(@PathVariable UUID id,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                HttpServletRequest request) {
        List<DateBlock> blocks = service.list(id, from, to);
        if (authorization.isOwner(request)) return blocks;
        // в note бывают имена гостей — посторонним не отдаём
        return blocks.stream()
                .map(b -> new DateBlock(b.id(), b.listingId(), b.startDate(), b.endDate(), b.type(), null))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DateBlock block(@PathVariable UUID id, @Valid @RequestBody CreateBlock r, HttpServletRequest request) {
        authorization.require(request);
        return service.block(id, r.startDate(), r.endDate(), r.type(), r.note());
    }

    @DeleteMapping("/{blockId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@PathVariable UUID id, @PathVariable UUID blockId, HttpServletRequest request) {
        authorization.require(request);
        service.unblock(id, blockId);
    }
}
