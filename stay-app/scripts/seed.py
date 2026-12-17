#!/usr/bin/env python3
"""Заполняет API демо-данными: объявления, цены (сезон/выходные) и несколько броней.

    OWNER_API_TOKEN=<токен> python3 scripts/seed.py           # локально (токен = OWNER_API_TOKEN бэкенда)
    API_URL=https://stay-backend.onrender.com/api python3 scripts/seed.py

Если объявления уже есть, скрипт ничего не делает (--force — добавить ещё раз).
Только стандартная библиотека. Даты считаются от сегодняшнего дня.
"""
import json
import os
import sys
import urllib.error
import urllib.request
from datetime import date, timedelta

API = os.getenv("API_URL", "http://localhost:8080/api").rstrip("/")
TOKEN = os.getenv("OWNER_API_TOKEN", "")


def call(method: str, path: str, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(API + path, data=data, method=method,
                                 headers={"Content-Type": "application/json",
                                          **({"Authorization": f"Bearer {TOKEN}"} if TOKEN else {})})
    try:
        with urllib.request.urlopen(req, timeout=90) as r:  # 90с: Render может просыпаться
            raw = r.read()
            return json.loads(raw) if raw else None
    except urllib.error.HTTPError as e:
        sys.exit(f"{method} {path} -> {e.code}: {e.read().decode()}")
    except urllib.error.URLError as e:
        sys.exit(f"Нет связи с {API}: {e.reason}")


def seasons(year: int):
    return [
        {"name": "лето", "from": f"{year}-06-01", "to": f"{year}-08-31", "multiplier": 1.5},
        {"name": "новый год", "from": f"{year}-12-25", "to": f"{year + 1}-01-10", "multiplier": 1.8},
    ]


# title, city, district, address, capacity, contact, type, rooms, wifi, parking, ac, condition, base price
LISTINGS = [
    ("Квартира с видом на озеро", "Cholpon-Ata", "Beach", "ул. Ленина, 12", 4, "@lake_owner", "Apartment", 2, 1, 1, 1, "Excellent", 4500),
    ("Студия в центре Бишкека", "Bishkek", "Center", "пр. Чуй, 100", 2, "@bishkek_studio", "Apartment", 1, 1, 0, 1, "Good", 2800),
    ("Гостевой дом у гор", "Karakol", "Mountain", "ул. Горная, 5", 6, "@karakol_house", "House", 3, 1, 1, 0, "Good", 5200),
    ("Двушка на Эркиндике", "Bishkek", "Center", "бул. Эркиндик, 40", 4, "@erkindik", "Apartment", 2, 1, 0, 1, "Good", 3300),
    ("Просторная квартира у парка", "Bishkek", "Center", "ул. Токтогула, 8", 5, "@park_flat", "Apartment", 3, 1, 1, 1, "Excellent", 4200),
    ("Недорогая комната в центре", "Bishkek", "Center", "ул. Киевская, 3", 2, "@cheap_room", "Apartment", 1, 1, 0, 0, "Basic", 1900),
    ("Уютная квартира в Оше", "Osh", "Center", "ул. Курманжан Датка, 21", 3, "@osh_home", "Apartment", 2, 1, 0, 1, "Good", 2300),
]


def main():
    if call("GET", "/listings") and "--force" not in sys.argv:
        print("Объявления уже есть, seed пропущен (--force чтобы добавить ещё).")
        return
    today = date.today()
    ids = []
    for title, city, district, addr, cap, contact, ptype, rooms, wifi, parking, ac, cond, base in LISTINGS:
        l = call("POST", "/listings", {"title": title, "city": city, "district": district, "address": addr,
                                       "capacity": cap, "ownerContact": contact, "propertyType": ptype,
                                       "rooms": rooms, "hasWifi": bool(wifi), "hasParking": bool(parking),
                                       "hasAc": bool(ac), "condition": cond})
        policy = {"currency": "KGS", "basePrice": base, "weekendMultiplier": 1.2,
                  "seasons": seasons(today.year) + seasons(today.year + 1)}
        call("PUT", f"/listings/{l['id']}/pricing", policy)
        ids.append(l["id"])
        print(f"+ {title}: {l['id']}")

    # Брони/блоки от сегодняшнего дня
    def d(n): return (today + timedelta(days=n)).isoformat()
    demo = [
        (ids[0], 5, 9, "BOOKED", "Гость Азамат"),
        (ids[0], 14, 17, "BOOKED", "Гость Айжан"),
        (ids[0], 25, 28, "BLOCKED", "Ремонт"),
        (ids[1], 2, 4, "BOOKED", "Командировка"),
        (ids[1], 10, 12, "BLOCKED", "Для своих"),
        (ids[2], 7, 14, "BOOKED", "Семья из Алматы"),
    ]
    for lid, a, b, t, note in demo:
        call("POST", f"/listings/{lid}/calendar", {"startDate": d(a), "endDate": d(b), "type": t, "note": note})

    q = call("GET", f"/listings/{ids[0]}/quote?checkIn={d(6)}&checkOut={d(8)}")
    w = call("GET", f"/listings/{ids[0]}/quote?checkIn={d(30)}&checkOut={d(33)}")
    print(f"\nГотово. Проверка: {d(6)}–{d(8)} занято={not q['available']}; "
          f"{d(30)}–{d(33)} свободно={w['available']}, итого {w['total']} {w['currency']}")
    print(f"Пример для бота: /check {ids[0]} {d(30)} {d(33)}")


if __name__ == "__main__":
    main()
