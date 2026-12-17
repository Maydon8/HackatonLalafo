package kg.lalafo.stay.listing.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import kg.lalafo.stay.listing.application.ListingService;
import kg.lalafo.stay.listing.domain.Listing;
import kg.lalafo.stay.listing.domain.ListingDraft;
import kg.lalafo.stay.shared.OwnerAuthorization;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/listings")
public class ListingController {
    private final ListingService service;

    private final OwnerAuthorization authorization;

    public ListingController(ListingService service, OwnerAuthorization authorization) {
        this.service = service; this.authorization = authorization;
    }

    public record CreateListing(@NotBlank @Size(max = 200) String title, @NotBlank String city,
                                @NotBlank String district, @Size(max = 300) String address,
                                @Min(1) @Max(100) int capacity, @Size(max = 100) String ownerContact,
                                @NotBlank String propertyType, @Min(1) @Max(50) int rooms,
                                boolean hasWifi, boolean hasParking, boolean hasAc, @NotBlank String condition) {}

    @GetMapping public List<Listing> list() { return service.list(); }

    @GetMapping("/{id}") public Listing get(@PathVariable UUID id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Listing create(@Valid @RequestBody CreateListing r, HttpServletRequest request) {
        authorization.require(request);
        return service.create(new ListingDraft(r.title(), r.city(), r.district(), r.address(), r.capacity(),
                r.ownerContact(), r.propertyType(), r.rooms(), r.hasWifi(), r.hasParking(), r.hasAc(), r.condition()));
    }
}
