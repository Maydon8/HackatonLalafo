"""Генерация синтетических данных, выбор и обучение модели рекомендации цены.

    python train.py            # перезаписывает data/ и models/

Что исправлено относительно исходного ноутбука:
  1. УТЕЧКА ЦЕЛИ. Раньше nearby_median_price считался как price * шум, то есть из ответа.
     Теперь это медиана «типичных» цен ДРУГИХ объявлений того же города и района
     (без самого объявления). Так же считает backend в продакшене.
  2. Район влиял на признаки, но не на цену. Теперь у района есть множитель.
  3. Модели сравниваются кросс-валидацией на обучающей части, а не выбираются заранее;
     тест используется один раз для финальной оценки.
  4. Рядом с моделью сохраняется metadata.json: версии, допустимые значения, метрики.
"""
import json
import sys
from datetime import datetime, timezone
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
import sklearn
from sklearn.compose import ColumnTransformer, TransformedTargetRegressor
from sklearn.ensemble import HistGradientBoostingRegressor, RandomForestRegressor
from sklearn.linear_model import LinearRegression
from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score
from sklearn.model_selection import KFold, cross_validate, train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder

from catalog import (CATEGORICAL, CITIES, CONDITIONS, FEATURES, NUMERIC, PRICE_FLOOR,
                     PRICE_STEP, PROPERTY_TYPES, SEASONS, TARGET, season_of)

ROOT = Path(__file__).resolve().parent
SEED = 42
N = 3000
MODEL_VERSION = "2.0"


def generate(n: int = N, seed: int = SEED) -> pd.DataFrame:
    rng = np.random.default_rng(seed)
    rows = []
    for _ in range(n):
        city = str(rng.choice(list(CITIES)))
        base, districts = CITIES[city]
        district = str(rng.choice(list(districts)))
        property_type = str(rng.choice(PROPERTY_TYPES, p=[0.8, 0.2]))
        rooms = int(rng.choice([1, 2, 3, 4, 5], p=[0.25, 0.35, 0.22, 0.13, 0.05]))
        capacity = int(rng.integers(max(1, rooms), rooms * 2 + 3))
        has_wifi = int(rng.choice([0, 1], p=[0.15, 0.85]))
        has_parking = int(rng.choice([0, 1], p=[0.55, 0.45]))
        has_ac = int(rng.choice([0, 1], p=[0.5, 0.5]))
        condition = str(rng.choice(CONDITIONS, p=[0.2, 0.55, 0.25]))
        month = int(rng.integers(1, 13))
        day_of_week = int(rng.integers(0, 7))  # понедельник = 0

        # «Типичная» цена объявления: только характеристики жилья, без даты и спроса
        typical = base * districts[district]
        if property_type == "House":
            typical *= 1.35
        typical *= 1 + 0.16 * (rooms - 1)
        typical *= 1 + 0.035 * (capacity - 2)
        typical *= {"Basic": 0.85, "Good": 1.0, "Excellent": 1.25}[condition]
        typical *= (1 + 0.04 * has_wifi) * (1 + 0.06 * has_parking) * (1 + 0.07 * has_ac)

        # Цена за конкретную ночь: сезон, выходные, загрузка, рыночный шум
        price = typical
        if city in ("Cholpon-Ata", "Karakol") and month in (6, 7, 8):
            price *= 1.65
        if city == "Karakol" and month in (12, 1, 2):
            price *= 1.35
        if day_of_week in (4, 5):  # пятница, суббота
            price *= 1.12
        occupancy = float(rng.uniform(0.1, 0.95))
        price *= 1 + (occupancy - 0.5) * 0.35
        price *= rng.normal(1.0, 0.12)
        price = max(PRICE_FLOOR, round(price / PRICE_STEP) * PRICE_STEP)

        rows.append(dict(city=city, district=district, property_type=property_type, rooms=rooms,
                         capacity=capacity, has_wifi=has_wifi, has_parking=has_parking, has_ac=has_ac,
                         condition=condition, month=month, day_of_week=day_of_week,
                         season=season_of(month), occupancy=round(occupancy, 2),
                         typical_price=typical, price_per_night=price))
    df = pd.DataFrame(rows)
    df["nearby_median_price"] = nearby_medians(df, rng)
    return df.drop(columns=["typical_price"])


def loo_median(values: np.ndarray) -> np.ndarray:
    """Медиана «остальных» для каждого элемента (сам элемент исключён)."""
    return np.array([np.median(np.delete(values, i)) for i in range(len(values))])


def nearby_medians(df: pd.DataFrame, rng: np.random.Generator) -> pd.Series:
    """Медиана типичных цен других объявлений района. В 15% случаев — уровня города:
    так backend ведёт себя, когда в районе мало объявлений."""
    out = pd.Series(np.nan, index=df.index)
    for _, g in df.groupby(["city", "district"]):
        out[g.index] = loo_median(g["typical_price"].to_numpy())
    city_level = pd.Series(np.nan, index=df.index)
    for _, g in df.groupby("city"):
        city_level[g.index] = loo_median(g["typical_price"].to_numpy())
    use_city = rng.random(len(df)) < 0.15
    out[use_city] = city_level[use_city]
    return out.round().astype(int)


def make_pipeline(regressor, log_target: bool = False) -> Pipeline:
    pre = ColumnTransformer([
        ("cat", OneHotEncoder(handle_unknown="error"), CATEGORICAL),
        ("num", "passthrough", NUMERIC),
    ])
    reg = TransformedTargetRegressor(regressor=regressor, func=np.log1p, inverse_func=np.expm1) \
        if log_target else regressor
    return Pipeline([("preprocessor", pre), ("model", reg)])


def candidates() -> dict:
    return {
        "Linear Regression (log target)": make_pipeline(LinearRegression(), log_target=True),
        "Random Forest": make_pipeline(RandomForestRegressor(
            n_estimators=150, max_depth=12, min_samples_leaf=3, random_state=SEED, n_jobs=-1)),
        "Gradient Boosting": make_pipeline(HistGradientBoostingRegressor(
            max_iter=300, learning_rate=0.06, random_state=SEED), log_target=True),
    }


def metrics(y_true, pred) -> dict:
    return {"mae": round(float(mean_absolute_error(y_true, pred)), 2),
            "rmse": round(float(np.sqrt(mean_squared_error(y_true, pred))), 2),
            "r2": round(float(r2_score(y_true, pred)), 4)}


def main() -> int:
    df = generate()
    (ROOT / "data").mkdir(exist_ok=True)
    (ROOT / "models").mkdir(exist_ok=True)
    df.to_csv(ROOT / "data" / "lalafo_synthetic_dataset.csv", index=False)

    X, y = df[FEATURES], df[TARGET]
    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=SEED)

    print(f"Данные: {len(df)} строк; корреляция nearby_median_price с ценой: "
          f"{df['nearby_median_price'].corr(df[TARGET]):.2f}")
    cv = KFold(n_splits=5, shuffle=True, random_state=SEED)
    report = {}
    for name, pipe in candidates().items():
        res = cross_validate(pipe, X_train, y_train, cv=cv, n_jobs=1,
                             scoring=("neg_mean_absolute_error", "neg_root_mean_squared_error", "r2"))
        report[name] = {"cv_mae": round(float(-res["test_neg_mean_absolute_error"].mean()), 2),
                        "cv_rmse": round(float(-res["test_neg_root_mean_squared_error"].mean()), 2),
                        "cv_r2": round(float(res["test_r2"].mean()), 4)}
        print(f"  {name:32s} {report[name]}")

    best = min(report, key=lambda k: report[k]["cv_mae"])
    model = candidates()[best].fit(X_train, y_train)
    test = metrics(y_test, model.predict(X_test))
    print(f"Лучшая по CV MAE: {best}; тест: {test}")

    final = candidates()[best].fit(X, y)  # финальная модель — на всех данных
    joblib.dump(final, ROOT / "models" / "lalafo_price_model.pkl", compress=3)

    city_median = {c: int(df[df.city == c]["nearby_median_price"].median()) for c in CITIES}
    meta = {
        "model_name": best,
        "model_version": MODEL_VERSION,
        "trained_at": datetime.now(timezone.utc).strftime("%Y-%m-%d"),
        "sklearn_version": sklearn.__version__,
        "rows": len(df),
        "features": FEATURES,
        "categories": {
            "city": {c: list(CITIES[c][1]) for c in CITIES},
            "property_type": PROPERTY_TYPES,
            "condition": CONDITIONS,
            "season": SEASONS,
        },
        "ranges": {"rooms": [1, 5], "capacity": [1, 13]},
        "city_median_price": city_median,
        "metrics": {"cv": report, "holdout_test": test},
        "disclaimer": "Синтетические данные: точность на реальном рынке не подтверждена.",
    }
    (ROOT / "models" / "metadata.json").write_text(json.dumps(meta, ensure_ascii=False, indent=2), encoding="utf-8")
    print("Сохранено: models/lalafo_price_model.pkl, models/metadata.json")
    return 0


if __name__ == "__main__":
    sys.exit(main())
