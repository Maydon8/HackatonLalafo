# Деплой: GitHub Pages (сайт) + Render (backend, ML, база)

Схема: `браузер → Pages (React) → Render: backend → Render: ml`, база — Render PostgreSQL.

## 0. Корень репозитория
`render.yaml`, `.github/`, `backend/`, `web/`, `ml/` должны лежать **в корне** репозитория. Если на GitHub они в подпапке
(`stay-app/stay-app/...`), перенесите содержимое на уровень выше: GitHub запускает workflow только из корневого `.github/`,
а Render ищет `render.yaml` в корне. Ветка может называться `main` или `master` — workflow работают с обеими.

## 1. Проверьте локально
См. README. Минимум: `mvn test` в backend, `python -m pytest` в ml, `npm run build` в web.

## 2. Render
1. Dashboard -> **New + -> Blueprint** -> выберите репозиторий. Render прочитает `render.yaml` и создаст: БД `stay-db`,
   сервисы `stay-backend` и `stay-ml`.
2. Когда спросит `CORS_ORIGINS` — введите адрес сайта: `https://<ваш-логин>.github.io` (без пути и без `/` на конце).
3. Подождите сборки (первая — 5–10 минут). Проверка:
   - `https://stay-backend.onrender.com/api/catalog` — JSON со справочником
   - `https://stay-ml.onrender.com/health` — `{"status":"ok",...}`
4. Если Render добавил к имени суффикс (`stay-ml-x1y2`), поправьте `ML_URL` в Environment сервиса `stay-backend`.
5. **Токен хозяина**: `stay-backend` -> Environment -> `OWNER_API_TOKEN` (сгенерирован автоматически). Им входят в кабинет.
6. Демо-данные (по желанию), с вашего компьютера:

       OWNER_API_TOKEN=<токен> API_URL=https://stay-backend.onrender.com/api python3 scripts/seed.py

   Первый запрос может идти до минуты — сервис просыпается.
7. Сверка справочников:
   `BACKEND_URL=https://stay-backend.onrender.com ML_URL=https://stay-ml.onrender.com python3 scripts/check_catalog.py`

## 3. GitHub Pages
1. Settings -> Pages -> Source: **GitHub Actions**.
2. Settings -> Secrets and variables -> Actions -> **Variables**:
   - `VITE_API_URL` = `https://stay-backend.onrender.com/api`
   - `BACKEND_URL` = `https://stay-backend.onrender.com`, `ML_URL` = `https://stay-ml.onrender.com` (для keep-alive)
3. Push в `main`/`master` -> сайт появится на `https://<логин>.github.io/<репозиторий>/`.
   Если он не собрался, Actions -> *Deploy web to GitHub Pages* -> Run workflow.

## Ограничения бесплатных тарифов
- Сервисы засыпают через ~15 минут; первый запрос после простоя — до минуты. `keepalive.yml` пингует их раз в 10 минут
  (GitHub может запускать cron с опозданием; в неактивных репозиториях он отключается через 60 дней). Перед демо откройте
  `/health` вручную.
- Если ML «спит», рекомендация вернёт 503 «ML-сервис недоступен…», остальное приложение работает.
- Бесплатная БД Render живёт ограниченное время (~30 дней): данные для демо держите в `scripts/seed.py`.
- 512 МБ памяти: у backend ограничен heap (`-Xmx300m`).

## Docker Compose (всё на одной машине)
    cp .env.example .env     # задайте OWNER_API_TOKEN
    docker compose up --build
backend `:8080`, ml `:8000`, PostgreSQL снаружи на `:5433`. Сайт: `cd web && npm install && npm run dev`.
