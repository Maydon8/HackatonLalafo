#!/usr/bin/env python3
"""Сверяет справочники backend (/api/catalog) и ML (/meta): города, районы, типы, состояния.

    python3 scripts/check_catalog.py                       # локально
    BACKEND_URL=https://... ML_URL=https://... python3 scripts/check_catalog.py

Запускайте после любых правок Catalog.java или ml/catalog.py. Код возврата 1 — есть расхождения.
"""
import json
import os
import sys
import urllib.request

BACKEND = os.getenv("BACKEND_URL", "http://localhost:8080").rstrip("/")
ML = os.getenv("ML_URL", "http://localhost:8000").rstrip("/")


def get(url):
    with urllib.request.urlopen(url, timeout=90) as r:
        return json.load(r)


def main() -> int:
    be, ml = get(f"{BACKEND}/api/catalog"), get(f"{ML}/meta")["categories"]
    be_cities = {c["code"]: sorted(d["code"] for d in c["districts"]) for c in be["cities"]}
    ml_cities = {c: sorted(d) for c, d in ml["city"].items()}
    checks = {
        "города и районы": be_cities == ml_cities,
        "типы жилья": sorted(o["code"] for o in be["propertyTypes"]) == sorted(ml["property_type"]),
        "состояния": sorted(o["code"] for o in be["conditions"]) == sorted(ml["condition"]),
    }
    for name, ok in checks.items():
        print(("OK   " if ok else "FAIL ") + name)
    if not checks["города и районы"]:
        print("  backend:", be_cities, "\n  ml:     ", ml_cities)
    return 0 if all(checks.values()) else 1


if __name__ == "__main__":
    sys.exit(main())
