# GeoResQ

GeoResQ is an academic prototype for location-based disaster alerts and rescue coordination.

## Acceptance Checks

### Browser Location Permission Denied (GQ-02)

1. Open `/` in a browser (HTTPS or `localhost`) with an active disaster alert published.
2. When the browser prompts for location access (`navigator.geolocation.getCurrentPosition`), click **Block / Deny**.
3. **Expected behaviour:**
   - The page remains fully usable: the Leaflet map, active disaster alerts list, public safety announcements, and navigation links all render normally.
   - The browser sends no nearby lookup. The nearby warning banner (`#nearby-banner`) stays hidden, and `#location-status` displays `"Location unavailable. Showing all public alerts and safety information."`.
   - No coordinates are stored as a tracking history, and no continuous GPS polling or browser push notifications occur.

## Deploying to Render

The repository includes a `render.yaml` Blueprint that provisions a Docker web
service plus a managed PostgreSQL 17 database and wires the datasource
environment variables automatically.

1. Push the branch containing `render.yaml` to GitHub.
2. In the [Render Dashboard](https://dashboard.render.com), choose **New → Blueprint**
   and connect the `GeoResQ` repository.
3. Review the resources (web service `georesq`, database `georesq-db`) and click
   **Apply**. The first build runs `mvn package -DskipTests` inside the Docker
   image; startup then applies the Flyway migrations to the empty database.
4. Open the generated `https://georesq.onrender.com` URL.

Notes:

- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME` and `DB_PASSWORD` are injected
  from the managed database. `COOKIE_SECURE=true` is set because Render serves
  the app over HTTPS.
- `plan: free` is used for both resources. Free web services spin down after
  inactivity, and free PostgreSQL databases expire after roughly 30 days; change
  the plans in `render.yaml` for a durable deployment.
- Schema changes are applied automatically by Flyway (`spring.flyway.enabled=true`).
  Hibernate runs in `validate` mode, so migrations are the source of truth.
