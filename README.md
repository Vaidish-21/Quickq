# QuickQ – Smart Queue Management & Waiting-Time Prediction System

Works for any organization with a queue (bank, hospital, college, government office, salon ...). The admin sets the organization name and adds the services; customers only book tokens.

Java 17+, Spring Boot 3.3, Spring MVC, Hibernate / Spring Data JPA, MySQL, Spring Security, Spring Mail, HTML/CSS/JS + Bootstrap.

## Status
- [x] Project setup and all dependencies (`pom.xml`)
- [x] Frontend (`src/main/resources/static`) – shows only data from the backend, no sample data
- [x] Backend (entities, repositories, services, controllers) – follows `API.md`
- [x] Security (Spring Security) and email (Spring Mail)

## Run
1. Install MySQL and create the database: `CREATE DATABASE quickq_db;`
2. Edit `src/main/resources/application.properties` (MySQL password, mail account).
3. `mvn spring-boot:run` and open http://localhost:8080

4. First start creates: admin account `admin@quickq.com` / `Admin@12345` (**change it**, or set `ADMIN_EMAIL` / `ADMIN_PASSWORD`), the organization row ("QuickQ", editable under Admin > Organization). No services are pre-loaded: the admin adds every service (Admin > Add service).
5. Log in as admin -> Add Staff. Customers register themselves. E-mail is skipped (logged only) until `spring.mail.*` is configured.

Secrets can be set as environment variables instead of editing the file: `DB_USERNAME`, `DB_PASSWORD`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`.
`API.md` lists every endpoint the frontend calls.

## Security implemented
- BCrypt password hashing; registration always creates `CUSTOMER`, admin-created users always `STAFF`.
- Session-cookie login (HttpOnly, SameSite=Lax), new session id on login (session-fixation protection), 30 min timeout.
- Role rules: `/api/customer/**` CUSTOMER, `/api/staff/**` STAFF, `/api/admin/**` ADMIN, other `/api/**` denied; the panel HTML pages are protected on the server too.
- CSRF protection (XSRF-TOKEN cookie, sent as `X-XSRF-TOKEN` by `js/api.js`).
- Login lockout: 5 wrong passwords -> 15 minutes (per email + IP).
- Input validation on every request body; passwords never returned; errors never leak stack traces.
- Security headers: CSP, X-Frame-Options DENY, Referrer-Policy, nosniff.
- Customers can only act on their own tokens (user id comes from the session, never from the request).
- Set `server.servlet.session.cookie.secure=true` once the site runs on HTTPS.

## Package layout (`src/main/java/com/quickq`)
`config` · `controller` · `entity` · `enums` · `repository` · `service` · `security` · `exception`
