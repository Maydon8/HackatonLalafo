import sys
from datetime import date
from pathlib import Path

import numpy as np
import pytest
from fastapi.testclient import TestClient

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

import train  # noqa: E402
from app.main import app  # noqa: E402

BODY = dict(city="Bishkek", district="Center", property_type="Apartment", rooms=2, capacity=4,
            has_wifi=True, has_parking=False, has_ac=True, condition="Good", date="2027-02-10",
            occupancy=0.5, nearby_median_price=3000)


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as c:
        yield c


def post(client, **over):
    return client.post("/predict", json={**BODY, **over})


def test_health_and_meta(client):
    assert client.get("/health").json()["status"] == "ok"
    meta = client.get("/meta").json()
    assert "Bishkek" in meta["categories"]["city"]


def test_predict_shape(client):
    r = post(client)
    assert r.status_code == 200
    d = r.json()
    assert d["currency"] == "KGS" and d["period"] == "per_night"
    assert d["suggested_price"] >= 700 and d["suggested_price"] % 50 == 0
    assert d["inputs_used"]["day_of_week"] == date(2027, 2, 10).weekday()  # среда = 2
    assert d["inputs_used"]["season"] == "Winter"


@pytest.mark.parametrize("field,value", [("city", "Бишкек"), ("district", "Beach"),
                                         ("property_type", "Castle"), ("condition", "Great")])
def test_unknown_values_are_rejected_not_guessed(client, field, value):
    assert post(client, **{field: value}).status_code == 422


def test_missing_nearby_falls_back_with_warning(client):
    d = post(client, nearby_median_price=None).json()
    assert d["inputs_used"]["nearby_source"] == "city_default"
    assert d["warnings"]


def test_out_of_range_is_clipped_with_warning(client):
    d = post(client, rooms=9).json()
    assert any("вне диапазона" in w for w in d["warnings"])


def test_bad_numbers_are_422(client):
    assert post(client, occupancy=1.5).status_code == 422
    assert post(client, rooms=0).status_code == 422


def test_domain_sanity(client):
    p = lambda **o: post(client, **o).json()["suggested_price"]
    assert p(city="Cholpon-Ata", district="Center", date="2027-07-14") > p(city="Cholpon-Ata", district="Center", date="2027-10-13")
    assert p(condition="Excellent") > p(condition="Basic")
    assert p(rooms=4, capacity=8) > p(rooms=1, capacity=2)
    assert p(nearby_median_price=6000) > p(nearby_median_price=2000)


def test_nearby_feature_does_not_depend_on_own_price():
    """Регрессия на утечку: меняем цену одной строки — её nearby_median_price не должен измениться."""
    df = train.generate(n=400, seed=7)
    g = df[(df.city == "Bishkek") & (df.district == "Center")]
    typical = np.arange(len(g), dtype=float) * 10 + 1000
    before = train.loo_median(typical)
    typical2 = typical.copy(); typical2[0] = 10**9
    after = train.loo_median(typical2)
    assert before[0] == after[0]
    assert df["nearby_median_price"].corr(df["price_per_night"]) < 0.8
