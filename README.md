# BeautyStudio – Backend (Spring Boot + PostgreSQL)

REST backend for a beauty studio specialised in **nails** and **eyelash extensions**: clients browse treatments,
check beauticians' availability and book appointments; staff manage their agenda; the owner (admin) manages
catalog, staff and statistics. Final project for the *Backend Programming* course.

## Tech stack
Java 17 · Spring Boot 3.3 · Spring Web · Spring Data JPA (Hibernate) · Spring Security + JWT (jjwt) ·
Bean Validation · PostgreSQL 16 · Maven · Lombok

## Features
- **User management**: register, login, profile (name, phone), change password, **profile image upload** (JPEG/PNG/WEBP, 2MB, magic-byte check)
- **JWT auth with 3 roles**: `ADMIN` (owner), `STAFF` (beautician), `CLIENT`
- **Domain model (9 tables)** with a **JOINED inheritance**: `BeautyService` → `NailService` (technique, nail art) / `LashService` (style, refill, curl)
- **Booking engine**: treatment duration, beautician's weekly working hours, no overlaps (row lock on the beautician), no double booking for the same client, price snapshot, cancellation up to 24h before
- **Availability**: free 30-minute slots for a beautician + treatment + day
- **Reviews**: one per completed appointment, average rating per beautician
- **Queries**: dynamic filters + sorting + pagination (JPA Specifications) on services and appointments; JPQL aggregations (revenue per service/category, ratings with `group by`); native SQL (monthly revenue); derived queries
- **Validation & structured errors** (`ApiError` JSON with field details) for 400/401/403/404/405/409/413/415/500/503
- **2 third-party APIs**
  1. **Nager.Date** (public holidays): the studio is closed on public holidays → bookings are rejected and the availability endpoint reports the holiday
  2. **Frankfurter / ECB** (exchange rates): `GET /api/services/{id}/price?currency=USD` shows prices in other currencies (for tourists)
  Both clients have timeouts; the holiday check fails open (booking still possible if the API is down) and holidays are cached per year.

## Data model
`users`, `categories`, `beauty_services` (root), `nail_services`, `lash_services`, `staff_services` (N:M staff↔treatments),
`working_hours`, `appointments`, `reviews`.
- Appointment N:1 client (User), N:1 staff (User), N:1 BeautyService · Review 1:1 Appointment
- WorkingHours: one row per staff member and weekday (unique)

## Roles & permissions
| Area | CLIENT | STAFF | ADMIN |
|---|---|---|---|
| Browse services, categories, staff, availability, prices, reviews | ✅ | ✅ | ✅ |
| Book, view, cancel own appointments; review completed ones | ✅ | ✅ | ✅ |
| Edit own working hours; own agenda; mark appointments COMPLETED/NO_SHOW (after start) | ❌ | ✅ | ✅ (any, any time) |
| Services/categories CRUD, assign treatments to staff, manage users & roles, stats | ❌ | ❌ | ✅ |

Public registration always creates a `CLIENT`; the admin promotes a user to `STAFF`.

## Run it
Requirements: JDK 17+, Maven, Docker (for PostgreSQL).

```bash
docker compose up -d                      # PostgreSQL on :5432
export JWT_SECRET="$(openssl rand -base64 48)"
export ADMIN_PASSWORD='Admin123!'         # seeds admin@beautystudio.com (needed by the Postman collection)
mvn spring-boot:run
```
API at `http://localhost:8080`. Tables are created automatically (`ddl-auto=update`); categories *Nails* and *Lashes* are seeded.

### Environment variables
| Variable | Required | Default | Description |
|---|---|---|---|
| `JWT_SECRET` | **yes** | – | HMAC secret, ≥ 32 characters |
| `JWT_EXPIRATION_MS` | no | 3600000 | Token lifetime |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | no | local docker values | PostgreSQL connection |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | no | `admin@beautystudio.com` / – | Seeded admin (skipped if password empty) |
| `UPLOAD_DIR` | no | `uploads` | Folder for profile images |
| `STUDIO_COUNTRY` | no | `IT` | ISO country code used for public holidays |
| `STUDIO_CURRENCY` | no | `EUR` | Currency of the stored prices |

See `.env.example`.

## Testing with Postman
Import `postman/BeautyStudio.postman_collection.json` and run the folders **in order** (Collection Runner, 71 requests).
Tokens and ids are saved automatically; emails are unique per run so the collection can be re-run; the booking day is
random (10–70 days ahead). Only *Upload profile image* needs a file picked manually.
If a run fails on a booking because the random day is a public holiday, simply run it again.

## Main endpoints
| Method | Path | Notes |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | public |
| GET/PUT | `/api/users/me` · PUT `/me/password` · PUT `/me/image` | authenticated |
| GET/PATCH/DELETE | `/api/admin/users[/{id}/role]` | admin |
| GET/POST/PUT/DELETE | `/api/categories` | GET public, rest admin |
| GET | `/api/services?q&type&categoryId&minPrice&maxPrice&maxDuration&sortBy&direction&page&size` | public |
| GET | `/api/services/{id}`, `/api/services/{id}/price?currency=USD` | public |
| POST/PUT/DELETE | `/api/services[/{id}]` | admin |
| GET | `/api/staff?serviceId`, `/api/staff/{id}`, `/{id}/working-hours`, `/{id}/availability?serviceId&date`, `/{id}/reviews`, `/{id}/rating` | public |
| PUT | `/api/staff/{id}/services` | admin |
| PUT | `/api/staff/{id}/working-hours` | staff (own) / admin |
| POST | `/api/appointments` | book |
| GET | `/api/appointments/mine` · `/api/appointments/{id}` | owner / staff / admin |
| GET | `/api/appointments?staffId&clientId&serviceId&status&from&to` | staff (own agenda) / admin |
| PATCH | `/api/appointments/{id}/cancel`, `/{id}/status` | status: staff/admin |
| POST | `/api/appointments/{id}/review` · DELETE `/api/reviews/{id}` | client / owner or admin |
| GET | `/api/stats/services`, `/revenue-by-category`, `/monthly-revenue`, `/staff-ratings` | admin |

## Security notes
BCrypt password hashing · stateless JWT · no secrets in the repo · role-based route rules + ownership checks ·
validated DTOs (entities never exposed) · upload type/size/magic-byte checks with random file names ·
errors never leak stack traces · registration cannot create privileged accounts.

## Notes / simplifications
Times are `LocalDateTime` in the server time zone. No payments, no rescheduling (cancel and rebook).
Nager.Date API v3 and Frankfurter v1 are used; check their documentation if endpoints change.
