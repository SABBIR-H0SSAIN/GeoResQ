# GeoResQ

<div align="center">

<img src="src/main/resources/static/images/georesq-logo.svg" alt="GeoResQ logo" width="140" />

<br />

**A modern disaster alert and real-time rescue coordination platform built with Java 21, Spring Boot 4.2, and PostgreSQL 17.**

[![CI](https://github.com/SABBIR-H0SSAIN/GeoResQ/actions/workflows/ci.yml/badge.svg)](https://github.com/SABBIR-H0SSAIN/GeoResQ/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot 4.2.0](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-V1--V7-CC0200?logo=flyway&logoColor=white)
![Tests](https://img.shields.io/badge/Tests-63_passing-2496ED?logo=docker&logoColor=white)

<br />

[Features](#features) &nbsp;·&nbsp; [Screenshots](#screenshots) &nbsp;·&nbsp; [Roles & Security](#roles-and-security) &nbsp;·&nbsp; [Architecture](#architecture) &nbsp;·&nbsp; [Getting Started](#getting-started) &nbsp;·&nbsp; [Deployment](#deployment) &nbsp;·&nbsp; [Testing](#testing)

</div>

## Features

| Feature | What you can do |
| :--- | :--- |
| **Hazard map & nearby alerts** | View live circular and rectangular disaster zones on an interactive Leaflet map. Run a one-shot location check with a 2-second IP fallback and zero tracking history. |
| **Privacy-safe public view** | Public visitors see active emergencies only as deduplicated ~28 km (0.25°) area markers, keeping exact citizen addresses private. |
| **Emergency requests** | Citizens submit categorized help requests (1–500 people), link active disaster alerts, and edit or cancel requests while `PENDING`. |
| **Rescue team verification** | Team leaders register one profile with optimistic locking (`@Version`). Verified teams toggle `AVAILABLE` / `UNAVAILABLE` status for dispatch. |
| **Distance-ranked dispatch** | Admins view verified, available teams ranked by Haversine distance and assign missions atomically with SQL-level double-booking protection. |
| **Live mission chat** | Citizens, assigned teams, and admins coordinate over private STOMP WebSockets with automatic 4-second HTTP polling fallback. |
| **Operations dashboard** | Track 10 real-time KPIs, publish disaster alerts (`DRAFT` → `ACTIVE` → `RESOLVED`), post safety announcements, and review user accounts. |

## Screenshots

<p align="center">
  <img src="docs/screenshots/01-public-hazard-map.png" alt="Public Hazard Map" width="100%" />
</p>

| Admin Operations Dashboard | Distance-Ranked Dispatch Queue |
| :---: | :---: |
| ![Admin Dashboard](docs/screenshots/11-admin-dashboard.png) | ![Dispatch Queue](docs/screenshots/12-admin-dispatch-queue.png) |
| **Citizen Emergency Requests** | **Mission Detail & Coordination** |
| ![Citizen Requests](docs/screenshots/06-citizen-requests.png) | ![Mission Detail](docs/screenshots/08-mission-detail.png) |

<details>
<summary><strong>Public Portal & Authentication (4 screenshots)</strong></summary>
<br />

| Active Disaster Alerts | Disaster Alert Detail |
| :---: | :---: |
| ![Active Disaster Alerts](docs/screenshots/02-disaster-alerts.png) | ![Disaster Alert Detail](docs/screenshots/03-alert-detail.png) |
| **Safety Announcements** | **Sign In** |
| ![Safety Announcements](docs/screenshots/04-safety-announcements.png) | ![Sign In](docs/screenshots/05-sign-in.png) |

</details>

<details>
<summary><strong>Citizen & Rescue Team Workflows (3 screenshots)</strong></summary>
<br />

| Submit Emergency Request | Rescue Team Profile & Availability |
| :---: | :---: |
| ![Submit Emergency Request](docs/screenshots/07-citizen-new-request.png) | ![Rescue Team Profile](docs/screenshots/09-rescue-team-profile.png) |

<p align="center">
  <strong>Rescue Team Missions</strong><br />
  <img src="docs/screenshots/10-rescue-team-missions.png" alt="Rescue Team Missions" width="75%" />
</p>

</details>

<details>
<summary><strong>Admin Management Views (3 screenshots)</strong></summary>
<br />

| Rescue Team Verification | Manage Disaster Alerts |
| :---: | :---: |
| ![Rescue Team Review](docs/screenshots/13-admin-team-review.png) | ![Manage Disaster Alerts](docs/screenshots/14-admin-alerts.png) |

<p align="center">
  <strong>User Account Oversight</strong><br />
  <img src="docs/screenshots/15-admin-users.png" alt="User Account Oversight" width="75%" />
</p>

</details>

## Roles and Security

| Capability | Public | `CITIZEN` | `RESCUE_TEAM` | `ADMIN` |
| :--- | :---: | :---: | :---: | :---: |
| Public hazard map, active alerts, nearby check, announcements | Read | Read | Read | Read |
| Self-registration (`CITIZEN` / `RESCUE_TEAM`) & sign-in | Allow | Allow | Allow | Allow |
| Submit, edit, or cancel `PENDING` emergency requests | `401` | Own | `403` | Full |
| Team profile management, availability toggle, withdraw | `401` | `403` | Own | Verify / Read |
| Eligible team ranking & mission dispatch | `401` | `403` | `403` | Full |
| Mission detail, status updates & live chat (REST + STOMP) | `401` | Own (read/chat) | Assigned | Full |
| Exact active incident map overlays | `401` | `403` | Assigned only | All active |
| Alerts, announcements, dashboard KPIs & user oversight | `401` | `403` | `403` | Full |

<details>
<summary><strong>Security Controls</strong></summary>
<br />

- **Sessions & CSRF** — `HttpOnly`, `SameSite=Lax` cookies (`Secure` via `COOKIE_SECURE`), global CSRF protection, and session/CSRF rotation on login.
- **Account Safety** — Public `ADMIN` signup rejected (`400`), BCrypt strength 10 (max 72 UTF-8 bytes, no NUL bytes), normalized emails, and disabled-account enforcement.
- **Private WebSockets & API Errors** — Inbound STOMP channel interceptor verifies mission participation; REST errors return RFC 9457 `ProblemDetail` without stack traces.

</details>

## Architecture

GeoResQ runs as a **Spring Boot 4.2.0 modular monolith** backed by **PostgreSQL 17** (`Flyway V1–V7`, `ddl-auto=validate`, `open-in-view=false`).

```mermaid
flowchart TD
    subgraph sg_clients ["Clients"]
        browser["Browser UI<br/>(Thymeleaf, Leaflet 1.9.4)"]
        chat_ui["Live Chat Client<br/>(STOMP + 4s HTTP Fallback)"]
        api_client["REST API Clients"]
    end
    subgraph sg_boundary ["Security and WebSocket Boundary"]
        sec_chain["Spring Security Filter Chain<br/>(Sessions, CSRF Rotation, RBAC)"]
        ws_guard["WebSocket Handshake and<br/>STOMP Channel Interceptor"]
    end
    subgraph sg_modules ["Domain Modules"]
        mod_auth["Auth and User<br/>(BCrypt, Seeder)"]
        mod_alert["Alert and Announcement<br/>(30s Cache Proxy, Proximity)"]
        mod_req_team["Request and Team<br/>(Ownership RBAC, 0.25 deg Grid)"]
        mod_mission["Mission and Dashboard<br/>(State Machine, Haversine)"]
        mod_chat["Mission Chat<br/>(STOMP Broker)"]
    end
    subgraph sg_data ["Persistence and Fallback"]
        pg[("PostgreSQL 17<br/>(Flyway V1-V7, Partial Unique Indexes)")]
        ip_api["ip-api.com<br/>(2s Timeout IP Fallback)"]
    end
    browser --> sec_chain
    api_client --> sec_chain
    chat_ui --> ws_guard
    chat_ui --> sec_chain
    sec_chain --> mod_auth
    sec_chain --> mod_alert
    sec_chain --> mod_req_team
    sec_chain --> mod_mission
    sec_chain --> mod_chat
    ws_guard --> mod_chat
    mod_mission --> mod_req_team
    mod_mission -. "AFTER_COMMIT push" .-> mod_chat
    mod_auth --> pg
    mod_alert --> pg
    mod_alert -. "missing lat/lng" .-> ip_api
    mod_req_team --> pg
    mod_mission --> pg
    mod_chat --> pg
```

<details>
<summary><strong>Domain Data Model (ER Diagram)</strong></summary>
<br />

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar email UK
    }
    ROLES {
        bigint id PK
        varchar name UK
    }
    USER_ROLES {
        bigint user_id PK, FK
        bigint role_id PK, FK
    }
    RESCUE_TEAMS {
        bigint leader_id FK, UK
        varchar verification
        varchar availability
    }
    EMERGENCY_REQUESTS {
        bigint citizen_id FK
        bigint alert_id
        varchar status
    }
    MISSIONS {
        bigint request_id FK
        bigint team_id FK
        varchar status
    }
    CHAT_MESSAGES {
        bigint mission_id FK
        bigint sender_id FK
    }
    DISASTER_ALERTS {
        bigint creator_id FK
        varchar zone_type
        varchar status
    }
    ANNOUNCEMENTS {
        bigint creator_id FK
        boolean published
    }
    USERS ||--o{ USER_ROLES : "assigned"
    ROLES ||--o{ USER_ROLES : "grants"
    USERS ||--o| RESCUE_TEAMS : "leads"
    USERS ||--o{ EMERGENCY_REQUESTS : "submits"
    USERS ||--o{ MISSIONS : "dispatches"
    EMERGENCY_REQUESTS ||--o{ MISSIONS : "assigned via"
    RESCUE_TEAMS ||--o{ MISSIONS : "executes"
    MISSIONS ||--o{ CHAT_MESSAGES : "contains"
    USERS ||--o{ CHAT_MESSAGES : "sends"
    USERS ||--o{ DISASTER_ALERTS : "authors"
    USERS ||--o{ ANNOUNCEMENTS : "publishes"
    DISASTER_ALERTS |o--o{ EMERGENCY_REQUESTS : "soft-linked"
```

</details>

<details>
<summary><strong>Rescue Dispatch & Live Chat Sequence</strong></summary>
<br />

```mermaid
sequenceDiagram
    autonumber
    participant cit as Citizen
    participant adm as Admin
    participant team as Rescue Team
    participant app as Application Services
    participant db as PostgreSQL 17
    participant stomp as STOMP Broker and Guard
    cit->>app: Submit emergency request (session + CSRF)
    app->>db: INSERT emergency_requests (PENDING)
    app-->>cit: 201 Created
    adm->>app: Query nearest verified available teams
    app->>db: Fetch VERIFIED + AVAILABLE idle teams
    app-->>adm: Candidates ranked by Haversine distance
    adm->>app: Assign mission (requestId, teamId)
    app->>db: INSERT missions (ASSIGNED) + sync request/team in one tx
    db-->>app: Transaction commit
    app->>stomp: AFTER_COMMIT push live status update
    app-->>adm: 201 Created
    team->>app: Update mission status
    app->>db: Validate transition, UPDATE (@Version), sync state
    db-->>app: Transaction commit
    app->>stomp: AFTER_COMMIT push live status update
    app-->>team: 200 OK
    alt STOMP connected
        cit->>stomp: Subscribe and send message
        stomp->>app: Verify participant and persist message
        stomp-->>team: Broadcast live message
    else STOMP disconnected (4s HTTP polling fallback)
        cit->>app: POST chat message via REST (CSRF)
        app->>db: INSERT chat_messages
        app->>stomp: Broadcast to connected subscribers
        team->>app: Poll chat history every 4s
    end
```

</details>

<details>
<summary><strong>Mission Lifecycle State Machine</strong></summary>
<br />

```mermaid
stateDiagram-v2
    [*] --> ASSIGNED : Admin assigns (Req ASSIGNED, Team UNAVAILABLE)
    ASSIGNED --> ACCEPTED : Team accepts (Req IN_PROGRESS)
    ASSIGNED --> DECLINED : Team declines (Req PENDING, Team restored)
    ACCEPTED --> ON_THE_WAY : Team departs (Req IN_PROGRESS)
    ACCEPTED --> CANCELLED : Cancelled (Req PENDING, Team restored)
    ON_THE_WAY --> ARRIVED : Team on site (Req IN_PROGRESS)
    ON_THE_WAY --> CANCELLED : Cancelled (Req PENDING, Team restored)
    ARRIVED --> COMPLETED : Rescue done (Req RESOLVED, Team restored)
    COMPLETED --> [*]
    DECLINED --> [*]
    CANCELLED --> [*]
```

</details>

<details>
<summary><strong>Key Engineering Highlights</strong></summary>
<br />

| Pattern | Design Rationale |
| :--- | :--- |
| **ACID Modular Monolith** | Keeps dispatch, request status, and team availability consistent in one transaction with `ddl-auto=validate`, `open-in-view=false`, and explicit `@EntityGraph` fetches. |
| **Strategy + 30s Cache Proxy** | Evaluates Haversine (`CIRCLE`) or Chebyshev (`SQUARE`) proximity over a 30s active-alert cache that evicts immediately on `ACTIVE` mutations. |
| **Partial Unique Indexes + `@Version`** | PostgreSQL partial unique indexes (`uq_missions_active_request`, `uq_missions_active_team`) prevent double-booking while JPA `@Version` catches concurrent edits (`409`). |
| **State Machine + `AFTER_COMMIT`** | Validates transitions in-domain and broadcasts STOMP updates only after database commit, preventing phantom notifications on rollback. |
| **Privacy-First Geolocation** | Public markers snap to deduplicated 0.25° (~28 km) grid centers; exact coordinates remain restricted to `ADMIN` and assigned `RESCUE_TEAM` members. |

</details>

## Getting Started

**Prerequisites:** Docker + Docker Compose (recommended), or JDK 21 + PostgreSQL 17.

```bash
# Option 1: Docker Compose (PostgreSQL 17 + GeoResQ)
cp .env.example .env && docker compose up --build

# Option 2: Local Maven + PostgreSQL
docker compose up -d postgres
DB_URL=jdbc:postgresql://localhost:5432/georesq DB_USERNAME=georesq_user DB_PASSWORD=pass \
  ADMIN_EMAIL=admin@georesq.local ADMIN_PASSWORD=ChangeMe123! ./mvnw spring-boot:run
```

Open `http://localhost:8080` and verify `/actuator/health` reports `{"status":"UP"}`.

## Deployment

### Deploy on Render (Blueprint)

GeoResQ includes a ready-to-use [`render.yaml`](render.yaml) Blueprint that provisions both the Docker web service and a managed PostgreSQL 17 database in one click.

1. Push the repository (including `render.yaml` and `Dockerfile`) to GitHub.
2. In the [Render Dashboard](https://dashboard.render.com), choose **New → Blueprint** and select the **GeoResQ** repository.
3. Review the services defined in `render.yaml` and click **Apply**.
4. In the `georesq` web service **Environment** tab, add `ADMIN_EMAIL` and `ADMIN_PASSWORD` (8–72 UTF-8 bytes) to seed the initial admin account, then redeploy.
5. Verify `https://<your-service>.onrender.com/actuator/health` returns `{"status":"UP"}`.

| Resource | Type | Configuration in `render.yaml` |
| :--- | :--- | :--- |
| **`georesq`** | Web Service (Docker) | Multi-stage `./Dockerfile`, `singapore` region, `/actuator/health`, `COOKIE_SECURE=true`, `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75.0`, auto-deploy enabled |
| **`georesq-db`** | PostgreSQL 17 | Database `georesq`, user `georesq_user`, `DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_USERNAME` / `DB_PASSWORD` auto-injected into `georesq` |

> **Note:** Render's `free` PostgreSQL plan expires after ~30 days and free web instances sleep on inactivity. Switch to `basic-256mb` (DB) and `starter` (web) for persistent production deployments.

<details>
<summary><strong>Self-Hosted Docker & Environment Variables</strong></summary>
<br />

```bash
docker build -t georesq .
docker run -d --name georesq -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://your-db-host:5432/georesq -e DB_USERNAME=georesq_user -e DB_PASSWORD=strong_db_pass \
  -e ADMIN_EMAIL=admin@yourdomain.org -e ADMIN_PASSWORD=YourStrongAdminPass123! -e COOKIE_SECURE=true georesq
```

| Variable | Default | Purpose |
| :--- | :--- | :--- |
| `PORT` | `8080` | HTTP server port (set automatically by Render) |
| `DB_URL` (or `DB_HOST`, `DB_PORT`, `DB_NAME`) | `jdbc:postgresql://localhost:5432/georesq` | PostgreSQL 17 JDBC connection |
| `DB_USERNAME`, `DB_PASSWORD` | `georesq_user`, `""` | Database credentials |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | `""` (disabled) | Optional idempotent startup admin (8–72 UTF-8 bytes) |
| `COOKIE_SECURE` | `false` | Marks session cookies `Secure` behind HTTPS/TLS (`true` on Render) |
| `JAVA_TOOL_OPTIONS` | — | JVM heap tuning (e.g. `-XX:MaxRAMPercentage=75.0` for containers) |

</details>

## Testing

```bash
./mvnw test    # 41 Surefire tests (40 unit + context IT; Docker required)
./mvnw verify  # Full 63-test suite (@WebMvcTest + PostgreSQL 17 Testcontainers)
```

| Layer | Count | Coverage |
| :--- | ---: | :--- |
| **Unit** (JUnit 5 + Mockito) | 40 | Proximity math, 30s cache eviction, domain rules, state machine, `AFTER_COMMIT` events, STOMP auth |
| **Web Security** (`@WebMvcTest`) | 7 | Role-based `401`/`403`/`409` boundaries, CSRF enforcement, HTTP chat fallback |
| **Integration** (PostgreSQL 17 Testcontainers) | 16 | Flyway `V1–V7`, session/CSRF rotation, RBAC, circle/square alerts, 0.25° privacy grid, `@Version` concurrency |

<details>
<summary><strong>Manual Acceptance Check (GQ-02: Location Permission Denied)</strong></summary>
<br />

1. Open `http://localhost:8080` with an active alert published and click **Block / Deny** on the browser geolocation prompt.
2. Confirm the Leaflet map, active alerts, announcements, and navigation remain fully usable.
3. Confirm no nearby lookup fires, `#nearby-banner` stays hidden, `#location-status` shows `"Location unavailable. Showing all public alerts and safety information."`, and no coordinates are stored or polled.

</details>
