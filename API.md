# QuickQ – REST API contract (what the frontend calls)

The pages in `src/main/resources/static` contain **no sample data**. They only show what these endpoints return.
Build the backend so every endpoint below exists with exactly these paths and JSON field names, and the frontend works without changes.

General rules
- Base path `/api`, JSON in / JSON out, session cookie login (`JSESSIONID`) – the browser sends it automatically.
- Success: `200` (or `201`) with JSON. Delete may return `204`.
- Errors: status code + `{ "message": "text shown to user", "errors": { "fieldName": "field message" } }` (`errors` only for validation, `400`).
  - `400` validation, `401` not logged in, `403` wrong role, `404` not found, `409` duplicate (email / service code) or business rule broken.
- Dates are ISO `yyyy-MM-dd`. Times are text like `11:30 AM`.
- Never return passwords.

## Roles / security (Spring Security)
| Path | Access |
|---|---|
| `/`, `*.html`, `/css/**`, `/js/**`, `/vendor/**`, `/api/auth/**`, `/api/public/**` | everyone |
| `/api/customer/**` | CUSTOMER |
| `/api/staff/**` | STAFF |
| `/api/admin/**` | ADMIN |

Passwords: BCrypt. Registration always creates role `CUSTOMER`. Admin-created staff always get role `STAFF`. Users are stored in one `users` table (`id, name, email, password, role, mobile`).

## Shared objects
**User**: `{ "id": 3, "name": "Rahul Sharma", "email": "rahul@x.com", "role": "CUSTOMER" }`

**Service**: `{ "id": 1, "serviceName": "...", "serviceCode": "RD", "averageTime": 5, "description": "...", "status": "ACTIVE" }`

**Token** (customer view and lists):
```
{ "id": 25, "tokenNumber": "RD-025", "serviceId": 1, "serviceName": "...", "customerName": "...",
  "bookingDate": "2026-11-21", "bookingTime": "11:30 AM",
  "status": "WAITING | CALLED | COMPLETED | ABSENT",
  "queuePosition": 4, "waitingMinutes": 20, "risk": "Low | Medium | High" }
```
`queuePosition`, `waitingMinutes`, `risk` only matter while status is `WAITING` (send `0`, `0`, `null` otherwise).

**Prediction rules (backend)**: `waitingMinutes = queuePosition x service.averageTime`. Risk: `<= 10` Low, `11-25` Medium, `> 25` High.
Queue is separate per service (one counter per service). Position = number of WAITING tokens of that service booked up to and including this one (by token sequence, today).

## Auth
| Method & path | Body | Response |
|---|---|---|
| `POST /api/auth/register` | `{ name, mobile, email, password }` | `201` User. `400` field errors, `409` `{message:"This email is already registered."}` |
| `POST /api/auth/login` | `{ email, password }` | `200` User (creates session). `401` `{message:"Invalid email or password."}` |
| `POST /api/auth/logout` | – | `200` |
| `GET /api/auth/me` | – | `200` User, or `401` |

## Public
| Path | Response |
|---|---|
| `GET /api/public/org` | `{ "name": "City Care Clinic", "type": "General" }` (default name `QuickQ`) |
| `GET /api/public/services` | `[Service]` – only `ACTIVE` ones |
| `GET /api/public/queue-status` | `[ { serviceId, serviceName, serviceCode, nowServing: "RD-021" or null, waitingCount, estimatedWaitMinutes, risk } ]` for active services. `estimatedWaitMinutes` = wait a **new** token would get = `(waitingCount + 1) x averageTime`; `risk` from that. |

## Customer
| Path | Body | Response |
|---|---|---|
| `GET /api/customer/dashboard` | – | `{ tokensToday, activeTokens, activeToken: Token or null, notifications: [ { subject, message } ] }` (latest 5 emails/notifications sent to this user) |
| `POST /api/customer/tokens/{serviceId}` | – | `201` Token. Steps: load service -> generate unique number `CODE-025` (3-digit sequence per service per day) -> save in `queue_tokens` -> compute position/wait/risk -> send confirmation email. `409` if the customer already has an active token for that service or service is inactive. |
| `GET /api/customer/tokens` | – | `[Token]` all of this customer's tokens, newest first |

## Staff
| Path | Response |
|---|---|
| `GET /api/staff/queue/{serviceId}` | `{ "currentlyServing": { tokenNumber, customerName } or null, "waiting": [ Token ] }` waiting in order |
| `POST /api/staff/queue/{serviceId}/call-next` | `{ "message": "Calling RD-022" }` – first WAITING -> CALLED. `409` if someone is already called or queue empty. |
| `POST /api/staff/queue/{serviceId}/complete` | `{ "message": "..." }` – CALLED -> COMPLETED, recalc positions, email waiting customers |
| `POST /api/staff/queue/{serviceId}/absent` | `{ "message": "..." }` – CALLED -> ABSENT, same recalculation |
| `GET /api/staff/tokens?serviceId=&date=&status=` | `[Token]` (all params optional) |

## Admin
| Path | Body | Response |
|---|---|---|
| `GET /api/admin/dashboard` | – | `{ totalTokensToday, completedTokens, waitingTokens, absentCustomers, queues: [ { serviceName, serviceCode, averageTime, waitingCount, estimatedWaitMinutes, risk } ] }` |
| `GET /api/admin/services` | – | `[Service]` all, active and inactive |
| `GET /api/admin/services/{id}` | – | Service |
| `POST /api/admin/services` | Service fields (no id) | `201` Service. `409` duplicate code |
| `PUT /api/admin/services/{id}` | Service fields | Service |
| `DELETE /api/admin/services/{id}` | – | `204`. `409` if it still has WAITING/CALLED tokens |
| `GET /api/admin/staff` | – | `[ { id, name, email, mobile } ]` users with role STAFF |
| `POST /api/admin/staff` | `{ name, email, mobile, password }` | `201`, role forced to STAFF. `409` duplicate email |
| `DELETE /api/admin/staff/{id}` | – | `204` |
| `GET /api/admin/org` / `PUT /api/admin/org` | `{ name, type }` | `{ name, type }` |

## Database tables to create (JPA entities)
- `users` – id, name, email (unique), password (BCrypt), role (enum CUSTOMER/STAFF/ADMIN), mobile
- `services` – id, serviceName, serviceCode (unique), averageTime, description, status (enum ACTIVE/INACTIVE)
- `queue_tokens` – id, tokenNumber, sequenceNo, service_id, user_id, bookingDate, bookingTime, status (enum)
- `organization` – id, name, type (single row)
- `notifications` – id, user_id, subject, message, sentAt (so the customer dashboard can list emails)

## First run
The database starts empty. The backend should create one ADMIN user on first start (for example from `CommandLineRunner`) and one `organization` row, so you can log in and add services and staff from the admin panel.
