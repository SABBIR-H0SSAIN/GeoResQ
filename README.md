# GeoResQ

GeoResQ is an academic prototype for location-based disaster alerts and rescue coordination.

## Acceptance Checks

### Browser Location Permission Denied (GQ-02)

1. Open `/` in a browser (HTTPS or `localhost`) with an active disaster alert published.
2. When the browser prompts for location access (`navigator.geolocation.getCurrentPosition`), click **Block / Deny**.
3. **Expected behaviour:**
   - The page remains fully usable: the Leaflet map, active disaster alerts list, public safety announcements, and navigation links all render normally.
   - The client falls back to `GET /api/v1/public/alerts/nearby` without `lat`/`lng` query parameters. If no IP geolocation header/lookup resolves a position, the endpoint returns `locationSource: "UNAVAILABLE"` with an empty `alerts` list.
   - The nearby warning banner (`#nearby-banner`) stays hidden (`d-none`), and `#location-status` displays `"Location unavailable. Showing all public alerts and safety information."`.
   - No coordinates are stored as a tracking history, and no continuous GPS polling or browser push notifications occur.
