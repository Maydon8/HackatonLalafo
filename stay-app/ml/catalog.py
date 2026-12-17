"""Допустимые значения признаков. Единый источник для генератора данных, обучения и API.

Эти же значения продублированы в backend (listing/domain/Catalog.java); их совпадение проверяет
scripts/check_catalog.py. Если меняете список — меняйте везде и переобучайте модель.
"""

CITIES = {
    # код: (базовая цена за ночь в KGS, {район: множитель})
    "Bishkek": (2500, {"Center": 1.10, "South": 1.00, "West": 0.95, "East": 0.95}),
    "Osh": (1800, {"Center": 1.10, "North": 0.95, "South": 1.00}),
    "Karakol": (2200, {"Center": 1.05, "Ak-Suu": 1.00, "Mountain": 1.10}),
    "Cholpon-Ata": (3000, {"Center": 1.05, "Beach": 1.15, "North": 0.95}),
    "Manas": (1700, {"Center": 1.05, "Spartak": 1.00, "North": 0.95}),
}
PROPERTY_TYPES = ["Apartment", "House"]
CONDITIONS = ["Basic", "Good", "Excellent"]
SEASONS = ["Spring", "Summer", "Autumn", "Winter"]

CATEGORICAL = ["city", "district", "property_type", "condition", "season"]
NUMERIC = ["rooms", "capacity", "has_wifi", "has_parking", "has_ac",
           "month", "day_of_week", "occupancy", "nearby_median_price"]
FEATURES = CATEGORICAL + NUMERIC  # те же 14 признаков, что в исходном ноутбуке
TARGET = "price_per_night"
PRICE_FLOOR = 700
PRICE_STEP = 50


def season_of(month: int) -> str:
    if month in (6, 7, 8):
        return "Summer"
    if month in (12, 1, 2):
        return "Winter"
    if month in (3, 4, 5):
        return "Spring"
    return "Autumn"
