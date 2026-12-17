"""Загрузка модели и расчёт рекомендации. Без зависимостей от FastAPI — легко тестировать."""
import json
from dataclasses import dataclass, field
from datetime import date
from pathlib import Path

import joblib
import pandas as pd

from catalog import (CATEGORICAL, FEATURES, NUMERIC, PRICE_FLOOR, PRICE_STEP, season_of)

BASE_DIR = Path(__file__).resolve().parent.parent
MODEL_PATH = BASE_DIR / "models" / "lalafo_price_model.pkl"
META_PATH = BASE_DIR / "models" / "metadata.json"


class InvalidFeatures(ValueError):
    """Значение вне словаря обучения: модель дала бы тихо неверный ответ, поэтому отказываем."""


@dataclass
class Prediction:
    suggested_price: float
    inputs_used: dict
    warnings: list = field(default_factory=list)


class PriceModel:
    def __init__(self, model_path: Path = MODEL_PATH, meta_path: Path = META_PATH):
        # .pkl выполняет код при загрузке — грузим только файл из этого репозитория.
        self.model = joblib.load(model_path)
        self.meta = json.loads(meta_path.read_text(encoding="utf-8"))
        self.cities: dict = self.meta["categories"]["city"]

    @property
    def info(self) -> dict:
        return {"name": self.meta["model_name"], "version": self.meta["model_version"]}

    def validate(self, city: str, district: str, property_type: str, condition: str) -> None:
        cats = self.meta["categories"]
        if city not in self.cities:
            raise InvalidFeatures(f"Неизвестный город '{city}'. Допустимо: {sorted(self.cities)}")
        if district not in self.cities[city]:
            raise InvalidFeatures(f"Район '{district}' не существует в '{city}'. Допустимо: {self.cities[city]}")
        if property_type not in cats["property_type"]:
            raise InvalidFeatures(f"Неизвестный тип жилья '{property_type}'. Допустимо: {cats['property_type']}")
        if condition not in cats["condition"]:
            raise InvalidFeatures(f"Неизвестное состояние '{condition}'. Допустимо: {cats['condition']}")

    def predict(self, *, city: str, district: str, property_type: str, rooms: int, capacity: int,
                has_wifi: bool, has_parking: bool, has_ac: bool, condition: str, day: date,
                occupancy: float, nearby_median_price: float | None) -> Prediction:
        self.validate(city, district, property_type, condition)
        warnings: list[str] = []

        lo_r, hi_r = self.meta["ranges"]["rooms"]
        lo_c, hi_c = self.meta["ranges"]["capacity"]
        if not lo_r <= rooms <= hi_r:
            warnings.append(f"Комнат {rooms} вне диапазона обучения {lo_r}-{hi_r}: использовано {min(max(rooms, lo_r), hi_r)}")
        if not lo_c <= capacity <= hi_c:
            warnings.append(f"Гостей {capacity} вне диапазона обучения {lo_c}-{hi_c}: использовано {min(max(capacity, lo_c), hi_c)}")
        rooms = min(max(rooms, lo_r), hi_r)
        capacity = min(max(capacity, lo_c), hi_c)

        source = "provided"
        if nearby_median_price is None:
            nearby_median_price = self.meta["city_median_price"][city]
            source = "city_default"
            warnings.append("Нет данных о ценах соседей: использована средняя по городу из обучающей выборки")

        occupancy = min(max(occupancy, 0.0), 1.0)
        row = {
            "city": city, "district": district, "property_type": property_type, "condition": condition,
            "season": season_of(day.month), "rooms": rooms, "capacity": capacity,
            "has_wifi": int(has_wifi), "has_parking": int(has_parking), "has_ac": int(has_ac),
            "month": day.month, "day_of_week": day.weekday(),  # понедельник = 0, как в обучении
            "occupancy": occupancy, "nearby_median_price": float(nearby_median_price),
        }
        frame = pd.DataFrame([row], columns=FEATURES)
        raw = float(self.model.predict(frame)[0])
        price = max(PRICE_FLOOR, round(raw / PRICE_STEP) * PRICE_STEP)
        used = {k: row[k] for k in ("season", "month", "day_of_week", "occupancy", "nearby_median_price")}
        used["nearby_source"] = source
        return Prediction(float(price), used, warnings)
