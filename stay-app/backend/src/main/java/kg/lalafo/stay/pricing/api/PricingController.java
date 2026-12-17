package kg.lalafo.stay.pricing.api;

import kg.lalafo.stay.pricing.application.PricingService;
import kg.lalafo.stay.pricing.domain.PricingPolicy;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import kg.lalafo.stay.shared.OwnerAuthorization;

@RestController
@RequestMapping("/api/listings/{id}/pricing")
public class PricingController {
    private final PricingService service;
    private final OwnerAuthorization authorization;

    public PricingController(PricingService service, OwnerAuthorization authorization) { this.service = service; this.authorization = authorization; }

    @GetMapping public PricingPolicy get(@PathVariable UUID id) { return service.get(id); }

    @PutMapping public PricingPolicy put(@PathVariable UUID id, @RequestBody PricingPolicy policy, HttpServletRequest request) {
        authorization.require(request);
        return service.set(id, policy);
    }
}
