package kg.lalafo.stay.listing.domain;

/** Данные нового объявления (без id). */
public record ListingDraft(String title, String city, String district, String address, int capacity,
                           String ownerContact, String propertyType, int rooms, boolean hasWifi,
                           boolean hasParking, boolean hasAc, String condition) {}
