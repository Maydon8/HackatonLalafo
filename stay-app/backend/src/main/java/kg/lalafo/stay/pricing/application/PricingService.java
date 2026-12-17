package kg.lalafo.stay.pricing.application;

import kg.lalafo.stay.listing.application.ListingService;
import kg.lalafo.stay.pricing.domain.*;
import kg.lalafo.stay.shared.ApiExceptionHandler.NotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.UUID;

@Service
public class PricingService {
    private final PricingPolicyRepository repo;

    private final ListingService listings;

    public PricingService(PricingPolicyRepository repo, ListingService listings) {
        this.repo = repo; this.listings = listings;
    }

    public java.util.Optional<PricingPolicy> find(UUID listingId) { return repo.find(listingId); }

    public PricingPolicy get(UUID listingId) {
        return repo.find(listingId).orElseThrow(() -> new NotFoundException("Pricing not set for listing " + listingId));
    }

    public PricingPolicy set(UUID listingId, PricingPolicy policy) {
        listings.get(listingId); // 404, если объявления нет
        repo.save(listingId, policy);
        return policy;
    }

    public PriceQuote quote(UUID listingId, LocalDate checkIn, LocalDate checkOut) {
        return PriceCalculator.quote(get(listingId), checkIn, checkOut);
    }
}
