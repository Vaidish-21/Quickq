# QuickQ – Smart Queue Management & Waiting-Time Prediction System

QuickQ replaces physical waiting lines with digital tokens. Customers book a token online and see their position, estimated waiting time and risk level without standing in line. Staff call and serve the tokens. The admin sets up the organization, services and staff.

It works for any organization that runs a queue: a bank, hospital, college, government office or salon. No services or sample data are pre-loaded. The admin adds everything.

## Table of Contents

1. [Problem Statement](#problem-statement)
2. [Features](#features)
3. [How the Waiting Time Is Predicted](#how-the-waiting-time-is-predicted)
4. [Tech Stack](#tech-stack)
5. [How to Run](#how-to-run)
6. [Admin Login](#admin-login)
7. [Database Tables](#database-tables)
8. [REST API Summary](#rest-api-summary)
9. [Security](#security)
10. [Project Structure](#project-structure)
11. [Future Improvements](#future-improvements)

## Problem Statement

People lose time standing in long lines without knowing how long they will wait. Organizations also find it hard to see how busy each counter is. QuickQ gives every customer a digital token with a live estimate, and gives staff and admins a clear view of each queue.

## Features

### Customer
- Register and log in
- See all active services and the live queue status (now serving, people waiting, estimated wait)
- Book a token for a service
- Track their token: queue position, estimated minutes and risk level (Low, Medium, High)
- View booking history and the latest notifications

### Staff
- See the waiting list for a service in order
- **Call next**, **Complete** or mark **Absent** for the current token
- View token records filtered by service, date and status

### Admin
- Dashboard: total tokens today, completed, waiting and absent, plus every queue's status
- Add, edit, activate or deactivate and delete services
- Add and remove staff accounts
- Set the organization name and type
- View all users

### Notifications
- Every notification is saved and shown on the customer dashboard
- Optional e-mail through Gmail for booking confirmations and queue updates

## How the Waiting Time Is Predicted

The estimate uses simple rules that can be explained. There is no guessing.

| Rule | Description |
|------|-------------|
| 1 | The **first** customer in a service's queue gets the time the admin set for that service (5 minutes if none was set). |
| 2 | Every **next** customer gets the previous customer's time **+ 5 minutes**. |
| 3 | Risk level: up to 10 min = **Low**, up to 25 min = **Medium**, more than 25 min = **High**. |

Example, with the admin's service time set to 10 minutes: 1st = 10, 2nd = 15, 3rd = 20, 4th = 25 minutes.

The estimate is recalculated every time a page loads, so it drops when people ahead are completed or marked absent. Each service has its own separate queue.

### Token life cycle

```
WAITING  →  CALLED  →  COMPLETED
                    ↘  ABSENT
```

Token numbers look like `RD-025`: the service code plus a 3-digit sequence per service per day.

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Java 17 |
| Framework | Spring Boot 3.3, Spring MVC |
| Database | MySQL with Spring Data JPA (Hibernate) |
| Security | Spring Security (BCrypt, sessions, CSRF) |
| E-mail | Spring Mail (Gmail SMTP) |
| Validation | Jakarta Bean Validation |
| Frontend | HTML, CSS, JavaScript, Bootstrap |
| Build tool | Maven |

## How to Run

**Requirements:** Java 17 or newer, Maven, MySQL.

1. Create the database in MySQL:
   ```sql
   CREATE DATABASE quickq_db;
   ```
2. Open `src/main/resources/application.properties` and set your MySQL password:
   ```properties
   spring.datasource.username=root
   spring.datasource.password=your_db_password
   ```
3. *(Optional)* To send real e-mails, set your Gmail address and a Gmail **App Password** (not your normal password):
   ```properties
   spring.mail.username=your-email@gmail.com
   spring.mail.password=your-app-password
   ```
   If you leave the placeholders, the app still works. E-mails are skipped and notifications still show inside the app.
4. Start the application:
   ```bash
   mvn spring-boot:run
   ```
   You can also run `QuickQApplication` from your IDE.
5. Open http://localhost:8080

### Keeping your own passwords out of Git

Put your real values in a file named `application-local.properties` in the project root. This file is listed in `.gitignore`, so it is never uploaded. Then run with the profile `local`:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## Admin Login

On the first start the app creates one admin account if none exists. The admin email and password are **not** listed here. They are given separately by the project owner.

To set your own admin account, use these environment variables before starting the app:

```
ADMIN_EMAIL=your-admin-email
ADMIN_PASSWORD=your-admin-password
```

Getting started after the first login:

1. Log in as admin
2. Set the organization name under **Admin → Settings**
3. Add services under **Admin → Add service**
4. Add staff under **Admin → Add staff**
5. Customers register themselves on the register page

## Database Tables

Tables are created automatically by Hibernate (`ddl-auto=update`).

| Table | Main columns |
|-------|--------------|
| `users` | id, name, email (unique), password (BCrypt), role (CUSTOMER / STAFF / ADMIN), mobile |
| `services` | id, serviceName, serviceCode (unique), averageTime, description, status (ACTIVE / INACTIVE) |
| `queue_tokens` | id, tokenNumber, sequenceNo, service_id, user_id, bookingDate, bookingTime, status |
| `organization` | id, name, type (single row) |
| `notifications` | id, user_id, subject, message, sentAt |

## REST API Summary

Base path `/api`, JSON in and out. The full list is in [`API.md`](API.md).

| Area | Examples |
|------|----------|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me` |
| Public | `GET /api/public/org`, `GET /api/public/services`, `GET /api/public/queue-status` |
| Customer | `GET /api/customer/dashboard`, `POST /api/customer/tokens/{serviceId}`, `GET /api/customer/tokens` |
| Staff | `GET /api/staff/queue/{serviceId}`, `POST .../call-next`, `POST .../complete`, `POST .../absent` |
| Admin | `GET /api/admin/dashboard`, services CRUD, staff add and delete, organization settings |

Errors return a status code and a JSON body: `{ "message": "...", "errors": { "field": "..." } }`.

## Security

- BCrypt password hashing. Registration always creates `CUSTOMER`, and admin-created users always get `STAFF`.
- Session-cookie login (HttpOnly, SameSite=Lax), new session id on login (session-fixation protection), 30-minute timeout.
- Role rules: `/api/customer/**` for customers, `/api/staff/**` for staff, `/api/admin/**` for admins. Other `/api/**` paths are denied, and the panel HTML pages are protected on the server too.
- CSRF protection (`XSRF-TOKEN` cookie, sent as `X-XSRF-TOKEN` by `js/api.js`).
- Login lockout: 5 wrong passwords block the account for 15 minutes (per e-mail and IP).
- Input validation on every request body. Passwords are never returned and errors never leak stack traces.
- Security headers: CSP, X-Frame-Options DENY, Referrer-Policy, nosniff.
- Customers can only act on their own tokens. The user id comes from the session, never from the request.
- Real passwords are kept out of the repository (see `application-local.properties` above).

Set `server.servlet.session.cookie.secure=true` once the site runs on HTTPS.

## Project Structure

```
quickq
├── pom.xml
├── API.md
├── README.md
└── src/main
    ├── java/com/quickq
    │   ├── config               app setup, first-run data
    │   ├── controller           Public, Auth, Customer, Staff, Admin controllers
    │   ├── entity               User, ServiceItem, QueueToken, Notification, Organization
    │   ├── enums                Role, ServiceStatus, TokenStatus
    │   ├── exception            error handling
    │   ├── repository           Spring Data JPA repositories
    │   ├── security             Spring Security, CSRF filter, login lockout
    │   └── service              queue logic, wait-time estimator, notifications, mail
    └── resources
        ├── application.properties
        └── static               HTML pages, css, js, fonts, vendor
```

## Future Improvements

- SMS notifications when a token is about to be called
- QR code on the token for quick check-in
- Reports and charts for peak hours and average waiting time
- Multiple counters per service
- Deployment with HTTPS

## Author

Developed by [Vaidish-21](https://github.com/Vaidish-21).
