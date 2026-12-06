<div align="center">

<img src="src/main/resources/static/images/georesq-logo.png" alt="GeoResQ logo" width="90" />

# GeoResQ

A disaster alert and rescue coordination platform that helps communities view active danger zones, report emergencies, and connect with verified rescue teams in real time while keeping exact citizen addresses private.  
Built with **Java 21**, **Spring Boot 4.2**, and **PostgreSQL 17**—combining interactive public hazard maps, strict role-based access control, and live team-to-citizen dispatch chat.

[![CI](https://github.com/SABBIR-H0SSAIN/GeoResQ/actions/workflows/ci.yml/badge.svg)](https://github.com/SABBIR-H0SSAIN/GeoResQ/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-007396?logo=openjdk&logoColor=white)
![Spring Boot 4.2.0](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-V1--V7-CC0200?logo=flyway&logoColor=white)
![Testcontainers](https://img.shields.io/badge/Testcontainers-16_of_63_tests-2496ED?logo=docker&logoColor=white)

[Features](#features) · [Roles & Security](#roles-and-security) · [Architecture](#architecture) · [Engineering Highlights](#key-engineering-highlights) · [Getting Started & Deployment](#getting-started-and-deployment) · [Testing](#testing)

</div>

## Features

- **Interactive Public Hazard Map & Privacy-Safe Alerts**: Live Leaflet 1.9.4 map displaying circular and rectangular danger zones with severity levels. Visitors can run a one-shot browser location check for nearby alerts with zero stored history (falling back to a 2-second IP lookup if GPS is omitted), while active emergencies appear publicly only as deduplicated **~28 km (0.25-degree)** area markers so exact citizen addresses remain private.
- **Citizen Emergency Requests**: Authenticated citizens submit categorized help requests with affected people count (1–500), exact coordinates visible only to authorized responders, optional disaster alert linking, and edit/cancel controls while `PENDING`.
- **Rescue Team Verification & Availability**: Each rescue leader registers one team profile that stays `PENDING` and `UNAVAILABLE` until an administrator verifies it. Profiles support conflict-safe editing (`@Version`, with rejected profiles automatically resubmitted for review), pre-approval withdrawal, and a verified-only `AVAILABLE` / `UNAVAILABLE` toggle.
- **Distance-Ranked Dispatch & Mission Lifecycle**: Administrators view eligible verified, available teams ranked by geographic (Haversine) distance and assign missions atomically—preventing double-booking at the database level—followed by a strict mission workflow (`ASSIGNED` → `ACCEPTED` → `ON_THE_WAY` → `ARRIVED` → `COMPLETED`, plus safe decline and cancellation paths).
- **Real-Time Mission Chat with Automatic Fallback**: Citizens, assigned rescue teams, and administrators coordinate in a private WebSocket STOMP chat room with live status pushes that automatically degrade to 4-second HTTP polling when disaster connectivity drops WebSockets.
- **Admin Dashboard & Safety Announcements**: Real-time overview of 10 operational KPIs, full disaster alert lifecycle management (`DRAFT` → `ACTIVE` → `RESOLVED`), draft-to-published safety announcements, and user account oversight.

## Roles and Security

GeoResQ separates public disaster awareness from authenticated rescue operations across four roles (`401` means sign-in required; `403` means signed in without permission):

| Capability / Resource | Public Visitor | `CITIZEN` | `RESCUE_TEAM` | `ADMIN` |
| :--- | :---: | :---: | :---: | :---: |
| Public hazard map, active alerts, nearby check, announcements | Read | Read | Read | Read |
| Self-registration (`CITIZEN` / `RESCUE_TEAM`), sign-in, CSRF | Allow | Allow | Allow | Allow |
| Submit, edit, or cancel `PENDING` emergency requests | `401` | Own only | `403` | Read/Edit/Cancel |
| Team profile management, availability toggle, withdraw | `401` | `403` | Own only | Read all / Verify |
| Eligible team ranking and mission dispatch | `401` | `403` | `403` | Full |
| Mission details, status updates, and live chat (REST & STOMP) | `401` | Own request (read/chat) | Assigned team | Full |
| Exact active incident map overlays | `401` | `403` | Assigned active only | All active |
| Alerts, announcements, dashboard KPIs, user oversight | `401` | `403` | `403` | Full |

- **Tamper-Proof Browser Sessions**: Authenticated sessions use `HttpOnly`, `SameSite=Lax` cookies (`Secure` via `COOKIE_SECURE`) across web pages, the REST API, and WebSocket STOMP connections, with global CSRF protection and fresh session/CSRF token rotation on login.
- **Safe Account & Password Handling**: Public `ADMIN` registration is rejected (`400`); administrators are seeded idempotently at startup. Emails are normalized to lowercase, passwords use BCrypt (strength 10, rejecting NUL bytes and inputs over 72 UTF-8 bytes), and disabled accounts (`enabled=false`) are blocked at sign-in.
- **Private Mission Chat & Clean Error Responses**: Every WebSocket `SUBSCRIBE` and `SEND` passes an inbound STOMP channel interceptor verifying destination allowlists and mission participation. API errors return standardized RFC 9457 `ProblemDetail` JSON (`400`/`401`/`403`/`404`/`409`/`500`) without exposing internal stack traces.

## Architecture

GeoResQ runs as one unified **Spring Boot 4.2.0** application organized into feature-based modules (**modular monolith**) rather than separate microservices, backed by **PostgreSQL 17** (`Flyway` migrations `V1`–`V7`, `ddl-auto=validate`) and `open-in-view=false` with explicit entity graphs for predictable queries.

### System and Security Architecture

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
        mod_auth["Auth and User<br/>(Account Factory, BCrypt, Seeder)"]
        mod_alert["Alert and Announcement<br/>(30s Caching Proxy, Proximity Strategies)"]
        mod_req_team["Request and Team<br/>(Ownership RBAC, 0.25 deg Grid)"]
        mod_mission["Mission and Dashboard<br/>(State Machine, Haversine Dispatch)"]
        mod_chat["Mission Chat<br/>(STOMP Controller, Simple Broker)"]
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
    mod_mission -. "AFTER_COMMIT status push" .-> mod_chat
    mod_auth --> pg
    mod_alert --> pg
    mod_alert -. "missing lat/lng" .-> ip_api
    mod_req_team --> pg
    mod_mission --> pg
    mod_chat --> pg
```

Every web visitor, REST API call, and live chat connection passes through a unified security barrier (Spring Security + WebSocket STOMP interceptor) to verify identity and permissions before reaching any feature module, with a fast 2-second IP lookup fallback when a visitor checks nearby alerts without GPS coordinates.

### Domain Data Model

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
    DISASTER_ALERTS |o--o{ EMERGENCY_REQUESTS : "soft-linked via alert_id"
```

Nine PostgreSQL tables store accounts, roles, rescue teams, alerts, announcements, help requests, missions, and chat messages, backed by database-level constraints and partial unique indexes that prevent double-booking active requests or teams (`emergency_requests.alert_id` is an indexed soft reference without a foreign key).

### Rescue Dispatch and Live Chat Flow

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
    app->>db: Validate state transition, UPDATE (@Version), sync request/team
    db-->>app: Transaction commit
    app->>stomp: AFTER_COMMIT push live status update
    app-->>team: 200 OK
    alt STOMP connected
        cit->>stomp: Subscribe to mission chat and send message
        stomp->>app: Channel interceptor verifies participant and persists message
        stomp-->>team: Broadcast live chat message
    else STOMP disconnected (4s HTTP polling fallback)
        cit->>app: Send chat message via REST API (CSRF)
        app->>db: INSERT chat_messages
        app->>stomp: Broadcast to connected STOMP subscribers
        team->>app: Poll mission chat history every 4s
    end
```

When a citizen requests help, an administrator assigns the nearest eligible team in one all-or-nothing database transaction before broadcasting live updates; if unstable connectivity drops WebSockets, mission chat automatically falls back to 4-second HTTP polling.

### Mission Lifecycle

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

Every mission follows a strict real-world sequence from dispatch to completion with safe decline and cancellation exits; invalid jumps return `409 Conflict`, and a `VERIFIED` team returns to `AVAILABLE` upon exit only if it was available before dispatch.

## Key Engineering Highlights

| Decision / Pattern | Plain-English Problem & Technical Trade-off |
| :--- | :--- |
| **Modular Monolith + ACID Sync** | Keeps mission dispatch, request updates, and team availability consistent inside one database transaction instead of fragile multi-service messaging—running 10 domain modules with `ddl-auto=validate`, `open-in-view=false`, and explicit `@EntityGraph` fetches. |
| **Strategy + 30s Caching Proxy** | Serves fast nearby-hazard checks without hitting PostgreSQL on every visitor load: pluggable proximity strategies evaluate Haversine (`CIRCLE`) or Chebyshev (`SQUARE`) distance over a 30-second active-alert cache that evicts immediately on `ACTIVE` changes (skipping `DRAFT` edits). |
| **Partial Unique Indexes + `@Version`** | Stops concurrent double-booking and stale browser overwrites: PostgreSQL partial unique indexes (`uq_missions_active_request`, `uq_missions_active_team`) enforce single active assignment in SQL, while JPA `@Version` catches stale concurrent edits (`409 Conflict`). |
| **State Machine + `AFTER_COMMIT` Events** | Prevents phantom status notifications if a database write rolls back: an enum-backed state machine validates mission transitions while domain events sync request/team state in-transaction and push live STOMP updates only on `AFTER_COMMIT`. |
| **Privacy-First Geolocation** | Protects citizen addresses on public maps while giving responders exact coordinates: visitor checks are one-shot with zero stored history, public incident markers snap to deduplicated 0.25-degree (~28 km) grid centers, and exact pins stay restricted to `ADMIN` and assigned `RESCUE_TEAM` members. |

## Getting Started and Deployment

**Prerequisites**: Docker + Docker Compose (recommended), or JDK 21 + PostgreSQL 17 with `./mvnw`.

### Local Quick Start (Docker Compose & Maven)

```bash
# Option 1: Docker Compose (starts PostgreSQL 17 + GeoResQ web app)
cp .env.example .env && docker compose up --build

# Option 2: Local Maven + PostgreSQL (or ./mvnw spring-boot:test-run for zero-setup Testcontainers)
docker compose up -d postgres
DB_URL=jdbc:postgresql://localhost:5432/georesq DB_USERNAME=georesq_user DB_PASSWORD=pass \
  ADMIN_EMAIL=admin@georesq.local ADMIN_PASSWORD=ChangeMe123! ./mvnw spring-boot:run
```

Open `http://localhost:8080` in your browser for the GeoResQ hazard map and portal, and verify the health check endpoint reports `{"status":"UP"}`.

### Deployment Guide (Docker / Production)

```bash
# Build multi-stage image (Maven + JDK 21 builder -> Alpine JRE 21 runtime) and run against PostgreSQL 17
docker build -t georesq .
docker run -d --name georesq -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://your-db-host:5432/georesq -e DB_USERNAME=georesq_user -e DB_PASSWORD=strong_db_pass \
  -e ADMIN_EMAIL=admin@yourdomain.org -e ADMIN_PASSWORD=YourStrongAdminPass123! -e COOKIE_SECURE=true georesq
```

| Variable | Default | Purpose |
| :--- | :--- | :--- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | `georesq`, `georesq_user`, `pass` | Initial PostgreSQL 17 database and credentials in Docker Compose |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/georesq`, `georesq_user`, `""` | Spring DataSource connection for local Maven or container runtime |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | `""` (disabled) | Optional idempotent startup admin account (set both or neither; password 8–72 UTF-8 bytes) |
| `COOKIE_SECURE` | `false` | Marks session cookies `Secure`; set `true` behind HTTPS/TLS |

**Production Checklist:**
- **HTTPS/TLS & Secure Cookies**: Terminate TLS at your reverse proxy or load balancer, enable forwarded headers, and set `COOKIE_SECURE=true`.
- **Strong Credentials & Managed PostgreSQL 17**: Inject a strong `ADMIN_PASSWORD` and database password via secrets management against managed PostgreSQL 17 (Flyway applies and validates `V1`–`V7` on boot).
- **Horizontal Scaling**: Externalize HTTP sessions and the 30-second active-alert cache to Redis, and switch the in-memory STOMP broker to RabbitMQ or ActiveMQ before running multiple replicas.
- **GeoIP, Rate Limiting & Metrics**: Replace plain-HTTP `ip-api.com` lookups with a local GeoIP database (e.g., MaxMind GeoLite2) or HTTPS provider, add rate limiting on public/auth flows, and export Micrometer metrics beyond the health check endpoint.

## Testing

GeoResQ includes **63 automated test cases** across three complementary layers—verifying core distance math and domain rules, web security boundaries, and full end-to-end workflows against a real PostgreSQL 17 database:

```bash
./mvnw test    # Surefire suite: 41 tests (40 unit + Spring Boot context IT; Docker required)
./mvnw verify  # Full suite: 63 tests including @WebMvcTest slices and PostgreSQL 17 Testcontainers
```

| Test Layer | Count | What It Proves |
| :--- | ---: | :--- |
| **Unit tests** (JUnit 5 + Mockito) | 40 | Distance math (Haversine & Chebyshev), 30s alert cache TTL/eviction, alert/team/request/mission business rules, mission state machine, `AFTER_COMMIT` events, and STOMP channel authorization |
| **Web security slices** (`@WebMvcTest`) | 7 | Role-based `401`/`403`/`409` boundaries, CSRF token enforcement, and HTTP chat fallback broadcasting |
| **Full-stack integration** (`@SpringBootTest` + PostgreSQL 17 Testcontainers) | 16 | Flyway `V1`–`V7` startup, session/CSRF rotation, negative RBAC checks, circle/square proximity alerts, 0.25-degree public map privacy, and optimistic locking under concurrent updates |

GitHub Actions CI automatically runs `./mvnw -B verify` on JDK 21 and verifies the multi-stage Docker image build on every push and pull request targeting `develop` or `main`.

### Manual Acceptance Test (GQ-02: Browser Location Permission Denied)

1. Open the public home page (`http://localhost:8080` or HTTPS) in a browser with an active disaster alert published and click **Block / Deny** when prompted for location access.
2. Verify the Leaflet map, active alerts, announcements, and navigation remain fully usable.
3. Verify no nearby lookup is sent, the nearby alert banner stays hidden, the location status message displays `"Location unavailable. Showing all public alerts and safety information."`, and no coordinates are stored or polled.
