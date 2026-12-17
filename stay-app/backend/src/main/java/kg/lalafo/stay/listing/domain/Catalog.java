package kg.lalafo.stay.listing.domain;

import java.util.List;
import java.util.Map;

/**
 * Справочник значений объявления. Коды совпадают с ml/catalog.py (проверка: scripts/check_catalog.py).
 * Модель знает только эти значения — любое другое дало бы тихо неверную рекомендацию.
 */
public final class Catalog {
    private Catalog() {}

    public record Option(String code, String label) {}
    public record City(String code, String label, List<Option> districts) {}

    private static Option o(String code, String label) { return new Option(code, label); }

    public static final List<City> CITIES = List.of(
            new City("Bishkek", "Бишкек", List.of(o("Center", "Центр"), o("South", "Юг"), o("West", "Запад"), o("East", "Восток"))),
            new City("Osh", "Ош", List.of(o("Center", "Центр"), o("North", "Север"), o("South", "Юг"))),
            new City("Karakol", "Каракол", List.of(o("Center", "Центр"), o("Ak-Suu", "Ак-Суу"), o("Mountain", "Горы"))),
            new City("Cholpon-Ata", "Чолпон-Ата", List.of(o("Center", "Центр"), o("Beach", "Пляж"), o("North", "Север"))),
            new City("Manas", "Манас", List.of(o("Center", "Центр"), o("Spartak", "Спартак"), o("North", "Север"))));

    public static final List<Option> PROPERTY_TYPES = List.of(o("Apartment", "Квартира"), o("House", "Дом"));
    public static final List<Option> CONDITIONS = List.of(o("Basic", "Базовое"), o("Good", "Хорошее"), o("Excellent", "Отличное"));

    public static Map<String, Object> asMap() {
        return Map.of("cities", CITIES, "propertyTypes", PROPERTY_TYPES, "conditions", CONDITIONS);
    }

    public static void validate(String city, String district, String propertyType, String condition) {
        City c = CITIES.stream().filter(x -> x.code().equals(city)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Неизвестный город: " + city));
        if (c.districts().stream().noneMatch(d -> d.code().equals(district)))
            throw new IllegalArgumentException("Район '" + district + "' не относится к городу " + city);
        if (PROPERTY_TYPES.stream().noneMatch(p -> p.code().equals(propertyType)))
            throw new IllegalArgumentException("Неизвестный тип жилья: " + propertyType);
        if (CONDITIONS.stream().noneMatch(p -> p.code().equals(condition)))
            throw new IllegalArgumentException("Неизвестное состояние: " + condition);
    }
}
