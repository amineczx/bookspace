# BookSpace

Real-time room and appointment booking: browse rooms, book a free slot, and watch availability update live for everyone, with conflict detection, role-based access and e-mail confirmations.

![Java 21](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3-6DB33F?logo=springboot&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-22-DD0031?logo=angular&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![MIT License](https://img.shields.io/badge/License-MIT-blue)

The user interface is in French.

![Week calendar](docs/screenshots/05-week-calendar.png)

## Features

**Roles** (JWT authentication)

| Role | Can do |
| --- | --- |
| `USER` | Sign up, browse and filter rooms, book, see and cancel their own bookings |
| `MANAGER` | Everything a user can, plus manage rooms, see and cancel every booking, view statistics |
| `ADMIN` | Everything a manager can, plus list user accounts (API) |

**Booking rules**

- A booking lasts from 30 minutes to 4 hours and cannot start in the past.
- Two active bookings of the same room cannot overlap. The room row is locked while booking, so concurrent requests cannot both succeed.
- The number of participants cannot exceed the room capacity, and inactive rooms cannot be booked.
- A user can cancel their own booking up to 1 hour before it starts. Managers and admins can cancel any booking.
- Rooms are deactivated, never deleted, so past bookings keep their room.

**Real time:** room schedules and the calendar refresh over WebSocket (STOMP) as soon as a booking is created or cancelled.

**E-mails:** a confirmation is sent for every new booking, and a notice for every cancellation. In development they are caught by [Mailpit](https://mailpit.axllent.org/).

**Statistics:** over the last 7 days, number of bookings and cancellations, occupancy rate per room (opening hours 08:00-20:00), bookings per day and top 5 rooms.

## Tech stack

| Layer | Technologies |
| --- | --- |
| Backend | Java 21, Spring Boot 3, Spring Security, JWT, Spring Data JPA, WebSocket (STOMP), Maven |
| Database | PostgreSQL 16, Flyway migrations |
| Frontend | Angular 22 (standalone components), Angular Material, Chart.js |
| E-mail | Spring Mail, Mailpit |
| Tests | JUnit, Testcontainers, Vitest |
| Delivery | Docker Compose, nginx |

## Architecture

```mermaid
flowchart LR
    B[Browser<br/>Angular app]
    N[nginx<br/>:4202]
    S[Spring Boot<br/>:8082]
    P[(PostgreSQL<br/>:5433)]
    M[Mailpit<br/>:8026]

    B -->|static files| N
    B -->|REST /api| N
    B <-->|WebSocket STOMP /ws| N
    N -->|proxy /api and /ws| S
    S -->|JPA / Flyway| P
    S -->|SMTP| M
```

## Getting started

### Prerequisites

- Git
- Docker with Docker Compose

### Run

```bash
git clone https://github.com/amineczx/bookspace.git
cd bookspace
cp .env.example .env
docker compose up -d --build
```

| Service | URL |
| --- | --- |
| Application | http://localhost:4202 |
| API | http://localhost:8082/api |
| Mailpit (e-mails) | http://localhost:8026 |
| PostgreSQL | `localhost:5433` |

Ports can be changed in `.env`. They are only published on `127.0.0.1`.

### Demo accounts

With the `dev` profile (the default in `.env.example`), demo accounts, rooms and bookings are created on first start.

| Role | E-mail | Password |
| --- | --- | --- |
| Admin | `admin@bookspace.local` | `Admin123!` |
| Manager | `manager@bookspace.local` | `Manager123!` |
| User | `user@bookspace.local` | `User123!` |

These credentials and the sample `JWT_SECRET` are for local use only.

To stop: `docker compose down` (add `-v` to also delete the database).

## Development without Docker for the app

Requires Java 21, Maven 3.9+ and Node.js 24. The backend also needs PostgreSQL on port 5433 (database, user and password `bookspace`) and an SMTP server on port 1026. The simplest way to get both is `docker compose up -d postgres mailpit`.

If the full stack is running, free the ports first: `docker compose stop backend frontend`.

Backend (bash):

```bash
cd backend
SPRING_PROFILES_ACTIVE=dev JWT_SECRET=dev-only-secret-change-me-0123456789abcdef mvn spring-boot:run
```

Backend (PowerShell):

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:JWT_SECRET = "dev-only-secret-change-me-0123456789abcdef"
mvn spring-boot:run
```

Frontend, in another terminal:

```bash
cd frontend
npm ci
npx ng serve
```

The application is served on http://localhost:4202 and proxies `/api` and `/ws` to the backend.

## API

All endpoints except register, login and health require an `Authorization: Bearer <token>` header. Errors are returned as Problem Details (`application/problem+json`).

| Method | Path | Description | Access |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Create a user account | Public |
| `POST` | `/api/auth/login` | Get a token | Public |
| `GET` | `/api/auth/me` | Current user | Authenticated |
| `GET` | `/api/rooms` | List rooms; filters `minCapacity`, `equipment`, `from`, `to` | Authenticated |
| `GET` | `/api/rooms/{id}` | Room details | Authenticated |
| `POST` `PUT` `DELETE` | `/api/rooms`, `/api/rooms/{id}` | Create, update, deactivate | Manager, Admin |
| `GET` | `/api/rooms/{id}/availability?date=` | 30-minute slots of a day | Authenticated |
| `POST` | `/api/bookings` | Book a room | Authenticated |
| `GET` | `/api/bookings/me` | My bookings | Authenticated |
| `GET` | `/api/bookings/calendar?from=&to=` | Calendar, other users' details hidden from users | Authenticated |
| `GET` | `/api/bookings` | All bookings; filters `roomId`, `date`, `status` | Manager, Admin |
| `PATCH` | `/api/bookings/{id}/cancel` | Cancel a booking | Owner, Manager, Admin |
| `GET` | `/api/stats` | Statistics of the last 7 days | Manager, Admin |
| `GET` | `/api/admin/users` | List users | Admin |
| `GET` | `/api/health` | Health check | Public |

Equipment values: `PROJECTOR`, `VIDEO_CONFERENCE`, `WHITEBOARD`, `SCREEN`, `SPEAKERS`.

The WebSocket endpoint is `/ws` (SockJS). The token is sent in the STOMP `CONNECT` frame, then clients subscribe to `/topic/bookings` or `/topic/rooms/{id}`.

### Examples

```bash
API=http://localhost:8082/api

# Log in and keep the token
TOKEN=$(curl -s -X POST $API/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"user@bookspace.local","password":"User123!"}' \
  | sed -E 's/.*"token":"([^"]+)".*/\1/')

# Rooms for at least 10 people with a projector
curl -s "$API/rooms?minCapacity=10&equipment=PROJECTOR" -H "Authorization: Bearer $TOKEN"

# Slots of room 1 on a given day
DAY=2027-03-15   # any future date
curl -s "$API/rooms/1/availability?date=$DAY" -H "Authorization: Bearer $TOKEN"

# Book it
curl -s -X POST $API/bookings \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d "{\"roomId\":1,\"title\":\"Sprint review\",\"start\":\"${DAY}T10:00:00\",\"end\":\"${DAY}T11:00:00\",\"participants\":5}"

# My bookings, then cancel one of them (replace 1 with its id)
curl -s $API/bookings/me -H "Authorization: Bearer $TOKEN"
curl -s -X PATCH $API/bookings/1/cancel -H "Authorization: Bearer $TOKEN"
```

## Tests

```bash
# Backend: unit and integration tests (Docker must be running, for Testcontainers)
cd backend && mvn test

# Frontend
cd frontend && npm ci && npm test -- --watch=false
```

## Screenshots

| Login | Rooms and filters |
| --- | --- |
| ![Login](docs/screenshots/01-login.png) | ![Rooms](docs/screenshots/02-rooms.png) |
| **Room schedule** | **Booking form** |
| ![Room schedule](docs/screenshots/03-room-schedule.png) | ![Booking form](docs/screenshots/04-booking-form.png) |
| **Week calendar** | **My bookings** |
| ![Week calendar](docs/screenshots/05-week-calendar.png) | ![My bookings](docs/screenshots/06-my-bookings.png) |
| **Admin dashboard** | **Room management** |
| ![Admin dashboard](docs/screenshots/07-admin-dashboard.png) | ![Room management](docs/screenshots/08-admin-rooms.png) |
| **Confirmation e-mail** | |
| ![Confirmation e-mail](docs/screenshots/09-confirmation-email.png) | |

## Project structure

```
bookspace/
├── backend/                  Spring Boot API
│   └── src/
│       ├── main/java/ma/amine/bookspace/
│       │   ├── auth/         registration and login
│       │   ├── security/     JWT filter and service
│       │   ├── user/         accounts and roles
│       │   ├── room/         rooms
│       │   ├── booking/      bookings, availability, calendar
│       │   ├── realtime/     WebSocket (STOMP)
│       │   ├── notification/ e-mails
│       │   ├── stats/        dashboard figures
│       │   ├── config/       security, clock, demo data
│       │   └── web/          error handling
│       ├── main/resources/   configuration and Flyway migrations
│       └── test/             unit and integration tests
├── frontend/                 Angular application, served by nginx
│   └── src/app/
│       ├── auth/             session, guards, interceptor
│       ├── core/             API and real-time services
│       └── pages/            screens
├── docs/screenshots/
├── docker-compose.yml
└── .env.example
```

## Author

**Mohamed Amine Bahadi** - [github.com/amineczx](https://github.com/amineczx)

## License

Released under the [MIT License](LICENSE).
