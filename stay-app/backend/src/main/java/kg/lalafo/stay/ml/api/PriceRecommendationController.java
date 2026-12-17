package kg.lalafo.stay.ml.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import kg.lalafo.stay.ml.application.PriceRecommendationService;
import kg.lalafo.stay.ml.application.PriceRecommendationService.Recommendation;
import kg.lalafo.stay.shared.OwnerAuthorization;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/listings/{id}/price-recommendation")
public class PriceRecommendationController {
    private final PriceRecommendationService service;
    private final OwnerAuthorization authorization;

    public PriceRecommendationController(PriceRecommendationService service, OwnerAuthorization authorization) {
        this.service = service; this.authorization = authorization;
    }

    public record Request(@NotNull LocalDate date) {}

    /** Только для хозяина. POST, потому что дорогой расчёт с обращением к внешнему сервису. */
    @PostMapping
    public Recommendation recommend(@PathVariable UUID id, @Valid @RequestBody Request r, HttpServletRequest request) {
        authorization.require(request);
        return service.recommend(id, r.date());
    }
}
