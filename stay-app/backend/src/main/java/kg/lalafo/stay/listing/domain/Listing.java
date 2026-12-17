package kg.lalafo.stay.listing.domain;

import java.util.UUID;

public record Listing(UUID id, String title, String city, String district, String address, int capacity,
                      String ownerContact, String propertyType, int rooms, boolean hasWifi, boolean hasParking,
                      boolean hasAc, String condition) {}
