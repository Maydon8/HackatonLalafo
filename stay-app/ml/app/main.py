"""FastAPI-сервис рекомендации цены за ночь.

ML только РЕКОМЕНДУЕТ цену. Стоимость бронирования считает backend по правилам хозяина (pricing).
"""
from contextlib import asynccontextmanager
import datetime as dt

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from app.predict import InvalidFeatures, PriceModel

state: dict = {}


@asynccontextmanager
async def lifespan(_: FastAPI):
    state["model"] = PriceModel()
    yield


app = FastAPI(title="StayCalendar ML", version="2.0", lifespan=lifespan)


class PredictRequest(BaseModel):
    city: str
    district: str
    property_type: str
    rooms: int = Field(ge=1, le=50)
    capacity: int = Field(ge=1, le=100)
    has_wifi: bool
    has_parking: bool
    has_ac: bool
    condition: str
    date: dt.date = Field(description="Ночь, для которой нужна цена. Месяц, день недели и сезон считаются из неё.")
    occupancy: float = Field(ge=0, le=1, description="Доля занятых ночей вокруг этой даты (календарь хозяина)")
    nearby_median_price: float | None = Field(
        default=None, gt=0, description="Медиана типичных цен соседних объявлений; null — взять среднюю по городу")


class PredictResponse(BaseModel):
    suggested_price: float
    currency: str = "KGS"
    period: str = "per_night"
    model: dict
    inputs_used: dict
    warnings: list[str]


@app.get("/health")
def health() -> dict:
    return {"status": "ok", "model": state["model"].info}


@app.get("/meta")
def meta() -> dict:
    """Допустимые значения — по ним backend сверяет свой справочник (scripts/check_catalog.py)."""
    m = state["model"].meta
    return {"categories": m["categories"], "model": state["model"].info, "metrics": m["metrics"]["holdout_test"],
            "disclaimer": m["disclaimer"]}


@app.post("/predict", response_model=PredictResponse)
def predict(req: PredictRequest) -> PredictResponse:
    model: PriceModel = state["model"]
    try:
        result = model.predict(
            city=req.city, district=req.district, property_type=req.property_type, rooms=req.rooms,
            capacity=req.capacity, has_wifi=req.has_wifi, has_parking=req.has_parking, has_ac=req.has_ac,
            condition=req.condition, day=req.date, occupancy=req.occupancy,
            nearby_median_price=req.nearby_median_price)
    except InvalidFeatures as e:
        raise HTTPException(status_code=422, detail=str(e)) from e
    return PredictResponse(suggested_price=result.suggested_price, model=model.info,
                           inputs_used=result.inputs_used, warnings=result.warnings)
