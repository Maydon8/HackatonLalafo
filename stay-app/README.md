# StayCalendar (LaLafo Stay)

Гость выбирает даты и сразу видит, свободно ли и сколько стоит. Хозяин ведёт календарь и цены в кабинете
и получает рекомендацию цены от ML.

```
Браузер -> web (React) -> backend (Spring Boot) -> PostgreSQL
                                   \-> ml (FastAPI) -> модель
```

| Папка | Что | Стек |
|---|---|---|
| `backend/` | API, календарь, цены, объявления, клиент ML | Java 21, Spring Boot 3.3, PostgreSQL, Flyway |
| `web/` | Страница гостя и кабинет хозяина | React, TypeScript, Vite |
| `ml/` | Рекомендация цены за ночь (см. `ml/README.md`) | Python, FastAPI, scikit-learn |
| `scripts/` | `seed.py` — демо-данные, `check_catalog.py` — сверка справочников | Python |
| `contracts/` | `openapi.yaml` | OpenAPI 3 |

## Запуск без Docker (Windows/Linux/macOS)
Нужны **JDK 21**, **Node 20+**, **Python 3.12+**. Maven ставить не нужно — есть `mvnw`. PostgreSQL ставить не нужно —
`DevServer` поднимает встроенный (данные стираются при остановке).

**1. ML** (терминал 1):

    cd ml
    python -m venv .venv
    .venv\Scripts\activate          # Linux/macOS: . .venv/bin/activate
    pip install -r requirements.txt
    uvicorn app.main:app --port 8000

**2. Backend** (терминал 2). Токен придумайте сами — тем же входите в кабинет.

    # Windows PowerShell
    $env:OWNER_API_TOKEN="мой-токен"; $env:ML_ENABLED="true"
    cd backend
    .\mvnw.cmd test-compile exec:java "-Dexec.mainClass=dev.DevServer" "-Dexec.classpathScope=test"

    # Linux/macOS
    cd backend && OWNER_API_TOKEN=мой-токен ML_ENABLED=true ./mvnw test-compile exec:java -Dexec.mainClass=dev.DevServer -Dexec.classpathScope=test

В логе должна быть строка `Токен хозяина задан (длина N симв.)`. Если вместо неё `OWNER_API_TOKEN НЕ задан` — переменная
не дошла до процесса: задавайте её **в том же окне**, где запускаете backend (запуск кнопкой Run в IDE окружение
PowerShell не видит — укажите переменную в настройках запуска).

**3. Сайт** (терминал 3): `cd web && npm install && npm run dev` -> http://localhost:5173

**4. Демо-данные** (терминал 4): `OWNER_API_TOKEN=мой-токен python scripts/seed.py` (PowerShell: сначала `$env:OWNER_API_TOKEN=...`).

Кабинет хозяина: http://localhost:5173/#/owner

С Docker и PostgreSQL: `docker compose up --build` (см. `DEPLOY.md`). Backend без `DevServer`:
`mvnw spring-boot:run` с переменными `DB_HOST`, `DB_PORT` (по умолчанию 5432; у compose 5433), `DB_NAME`, `DB_USER`, `DB_PASSWORD`.

## Правила
- Чтение открыто. Создание объявлений, цены, блоки дат, **рекомендация цены** — только с `Authorization: Bearer <OWNER_API_TOKEN>`.
  Токен один на всех хозяев: отдельных аккаунтов пока нет.
- Заметки к броням видит только хозяин.
- Заезд не в прошлом; `quote` — до 90 ночей; блок — до 366 дней. «Сегодня» — по Бишкеку.
- Город, район, тип жилья и состояние — только из справочника (`GET /api/catalog`); он совпадает с ML.
- ML только подсказывает цену. Если ML недоступен, рекомендация отвечает 503, остальное работает.

## Тесты
    cd backend && mvnw test         # правила цен, рекомендация (без Spring и без моков)
    cd ml && python -m pytest -q    # API, словари, утечка, здравый смысл модели
    cd web && npm run build         # проверка типов
