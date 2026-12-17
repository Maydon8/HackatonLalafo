package kg.lalafo.stay.ml.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Признаки для модели. occupancy — доля занятых ночей вокруг даты (0..1).
 * nearbyMedianPrice — медиана базовых цен соседей; null, если соседей мало (ML возьмёт среднее по городу).
 */
public record PriceFeatures(String city, String district, String propertyType, int rooms, int capacity,
                            boolean hasWifi, boolean hasParking, boolean hasAc, String condition,
                            LocalDate date, double occupancy, BigDecimal nearbyMedianPrice) {}
