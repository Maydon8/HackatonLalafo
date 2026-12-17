# Deploy StayCalendar to Render

The repository root contains `render.yaml`. The blueprint creates a React static site, Spring Boot API, FastAPI pricing service, and PostgreSQL database.

## Deploy

1. Push this repository to GitHub.
2. In Render, open **New → Blueprint**, connect the GitHub repository, and select the repository root. Review the four resources and apply the blueprint.
3. Open the `stay-web` static site settings and note its public URL, such as `https://stay-web.onrender.com`.
4. In the `stay-backend` service environment, set `CORS_ORIGINS` to that exact site origin (scheme and host only, no trailing slash). Save and redeploy the backend.
5. Wait for the three services to finish deploying. Check:
   - `https://stay-web.onrender.com`
   - `https://stay-backend.onrender.com/api/catalog` (catalog JSON)
   - `https://stay-ml.onrender.com/health` (status JSON)
6. In Render, open `stay-backend` → **Environment** and copy `OWNER_API_TOKEN`. Use it to sign in to the owner page at `https://stay-web.onrender.com/#/owner`.

The blueprint sets the frontend API URL and configures the backend to use Render Postgres and the ML service. If Render changes either service's generated hostname, update `ML_URL` on `stay-backend` to the ML service's URL and redeploy.

## Optional demo listing

From the repository root, run this locally with the token from Render:

```sh
OWNER_API_TOKEN='<token>' API_URL='https://stay-backend.onrender.com/api' python3 stay-app/scripts/seed.py
```

## Free plan notes

Free web services spin down after 15 minutes without inbound traffic and can take about a minute to wake. Free Render Postgres expires after 30 days; upgrade it before expiry to retain its data. See [Render's free instance limits](https://render.com/docs/free). For persistent use, choose paid services and a paid database plan.
