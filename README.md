# BOX Cinema — Cinema Management & Online Ticketing System

**BOX Cinema** is a full-stack web application built with **Spring Boot 3 (Java 17)**, **Thymeleaf**, and **MySQL 8 / TiDB Cloud** for managing multi-branch cinema operations, online & counter ticket sales, concessions (F&B), automated PayOS payments and payouts, QR e-ticket check-in, refund governance, and a bilingual AI customer assistant.

- **Live Deployment:** https://box-cinema.onrender.com
- **Team:** MockProject — Group 5

---

## Key Features

### Customer & Guest Experience
- **Movie Discovery & Showtimes:** Browse now-showing and upcoming movies, filter by cinema branch, genre, format, and showtime date, and read or write verified movie reviews.
- **Interactive Seat & Concessions Booking:** Real-time seat map selection (Standard, VIP, Couple seats) with timed seat holds, automatic hold expiration cleanup, popcorn & drink combos, and promo voucher redemption.
- **Online Checkout (PayOS Collection):** Instant VietQR / PayOS payment link generation, webhook verification, and automated confirmation emails.
- **E-Tickets & QR Codes:** Cryptographically signed ZXing QR tickets viewable online and sent via transactional email.
- **Self-Service Support, Refunds & Appeals:** Submit customer inquiries, request item-level or combo-component refunds (including for cinema incidents or F&B issues), save encrypted recipient bank accounts, track PayOS payout status, and submit or reply to refund appeals.
- **Bilingual AI Assistant (Gemini API):** Built-in floating assistant powered directly by Google Gemini with real-time catalog context and automatic English / Vietnamese responses.
- **Account & Security:** Registration, email OTP verification, password reset, Google OAuth2/OIDC login & account linking, Argon2id password hashing, and dark/light theme support.

### Counter Staff Portal
- **Counter POS (`/staff/pos`):** Fast walk-in ticket & F&B counter checkout with cash or PayOS QR payment and shift revenue tracking.
- **QR Ticket Check-In:** Scan and validate customer e-ticket QR codes with branch-scoped verification and duplicate-scan protection.
- **F&B Fulfillment Queue:** Track concession preparation/pickup, log delivery exceptions (missing/wrong/out-of-stock items), and handle replacement fulfillment.

### Cinema Manager Portal
- **Branch Operations:** Manage showtimes, branch promotions/vouchers, customer feedback & inquiries, and cinema-level operational reports.
- **Refund & Incident Authority:** Verify and approve branch refund requests, manage showtime cancellation mass incidents and bulk refunds, handle F&B compensation cases, and initiate automated PayOS payouts within branch authority.

### System Administrator Portal
- **Global Catalog & Governance:** Manage movies, cinemas, auditorium rooms, food & combo catalog, accounts, and system-wide promotions.
- **Manager Governance & Handover:** Assign, transfer/hand over, suspend, or reactivate Cinema Managers with full audit trails and Admin replacement operations takeover when a branch has no active Manager.
- **Monitoring & Security:** Refund governance limits, PayOS payout reconciliation, operational anomaly alerts, and user activity logs.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.3.5, Spring Web MVC, Spring Data JPA (Hibernate 6), Spring Security 6 |
| **Frontend** | Thymeleaf, Bootstrap 5.3, Vanilla ES Modules JavaScript, Custom Dark/Light CSS Theme |
| **Database** | MySQL 8.0 / TiDB Cloud Serverless (HikariCP connection pool) |
| **Security & Crypto** | Argon2id (BouncyCastle), HMAC-SHA256, AES-256-GCM (bank account encryption), Google OIDC + PKCE, CSRF protection |
| **Integrations** | PayOS Payment (Collection) & PayOS Payout (Disbursement), Cloudinary (media storage), Mailjet API / Gmail SMTP (transactional email outbox), Google Gemini API (AI chatbot), ZXing (QR codes) |
| **Deployment** | Multi-stage Docker (`maven:3.9-eclipse-temurin-17` → `eclipse-temurin:17-jre-jammy`) on Render |

---

## Project Structure

```text
├── database/
│   └── init_database.sql        # Complete 67-table schema + initial seed data (MySQL 8 & TiDB Cloud)
├── src/
│   ├── main/
│   │   ├── java/com/boxcinema/
│   │   │   ├── admin/           # Admin controllers, governance, anomaly detection, management services
│   │   │   ├── auth/            # Authentication, OTP, password policy, Google OAuth2/OIDC
│   │   │   ├── common/          # Shared entities, repositories, security, email, encryption, QR utilities
│   │   │   ├── customer/        # Movies, showtimes, booking, PayOS checkout, profile, AI chatbot
│   │   │   ├── manager/         # Branch manager controllers & services
│   │   │   ├── refund/          # Refunds, incidents, F&B compensation, appeals, PayOS payouts, notifications
│   │   │   └── staff/           # Counter POS, QR check-in, F&B fulfillment
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── static/          # CSS, ES module JS, images & brand assets
│   │       └── templates/       # Thymeleaf views (admin, auth, customer, fragments, manager, staff)
│   └── test/                    # Unit & integration test suites
├── Dockerfile                   # Production multi-stage container build
├── pom.xml                      # Maven configuration & dependencies
└── README.md
```

---

## Getting Started

### Prerequisites
- **Java 17** (JDK 17+)
- **Maven 3.9+**
- **MySQL 8.0+** or **TiDB Cloud Serverless**

### 1. Initialize the Database
Run the consolidated initialization script against your MySQL 8 or TiDB Cloud instance:

```bash
mysql -u root -p < database/init_database.sql
```

This creates the `box_cinema` database, all **67 tables**, indexes, initial seed data (genres, cinemas, rooms, seats, movies, showtimes, sample accounts, F&B catalog, promotions), and default refund/F&B policy configurations.

### 2. Configure Environment Variables
Create a local `.env` file in the project root (ignored by Git) or set environment variables directly in your hosting platform (e.g., Render):

```env
# Server & Public URL
PORT=8080
PUBLIC_BASE_URL=http://localhost:8080
TICKET_PUBLIC_BASE_URL=http://localhost:8080
BOX_SESSION_COOKIE_SECURE=false

# Database (MySQL 8 / TiDB Cloud)
DB_URL=jdbc:mysql://localhost:3306/box_cinema?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true&characterEncoding=UTF-8
DB_USERNAME=root
DB_PASSWORD=your_db_password

# PayOS Collection (Ticket & F&B Checkout)
# Use MOCK for local testing without live credentials, or LIVE with real HTTPS URLs & keys
PAYOS_COLLECTION_MODE=MOCK
PAYOS_CLIENT_ID=
PAYOS_API_KEY=
PAYOS_CHECKSUM_KEY=
PAYOS_RETURN_URL=http://localhost:8080/booking/buy-tickets
PAYOS_CANCEL_URL=http://localhost:8080/booking/buy-tickets

# PayOS Payout (Refund Disbursement — strictly separate keys required in LIVE mode)
PAYOS_PAYOUT_MODE=MOCK
PAYOS_PAYOUT_CLIENT_ID=
PAYOS_PAYOUT_API_KEY=
PAYOS_PAYOUT_CHECKSUM_KEY=

# AES-256-GCM Encryption Key for Customer Bank Data (required >= 32 chars in LIVE mode)
BANK_DATA_ENC_KEY=replace_with_a_32_plus_char_random_secret_key

# Optional Integrations
GOOGLE_CLIENT_ID=
GOOGLE_CLIENT_SECRET=
GOOGLE_REDIRECT_URI=http://localhost:8080/login/oauth2/code/google
MAIL_USERNAME=
MAIL_PASSWORD=
MAILJET_API_KEY=
MAILJET_SECRET_KEY=
MAILJET_SENDER_EMAIL=
CLOUDINARY_CLOUD_NAME=
CLOUDINARY_API_KEY=
CLOUDINARY_API_SECRET=
GEMINI_API_KEY=
```

> **Note for LIVE Production Mode:** When `PAYOS_COLLECTION_MODE=LIVE` and `PAYOS_PAYOUT_MODE=LIVE`, the application enforces startup validation requiring non-empty HTTPS return/cancel URLs, strictly distinct Collection vs. Payout PayOS credentials, and a `BANK_DATA_ENC_KEY` of at least 32 characters (or Base64-encoded 32+ bytes).

### 3. Run Locally

```bash
mvn spring-boot:run
```

Then open http://localhost:8080 in your browser.

---

## Running Tests

Tests run in `MOCK` PayOS mode by default (configured in `pom.xml`):

```bash
# Compile main & test sources
mvn test-compile

# Run test suite (requires local MySQL database `box_cinema_test`)
mvn test
```

---

## Docker & Cloud Deployment

Build and run the production container locally using the included multi-stage `Dockerfile`:

```bash
docker build -t box-cinema .
docker run -p 8080:8080 --env-file .env box-cinema
```

On **Render**, connect the repository as a Docker Web Service, configure the environment variables above (with `BOX_SESSION_COOKIE_SECURE=true`, `PUBLIC_BASE_URL=https://<your-domain>`, and TiDB Cloud SSL `DB_URL`), and deploy from `main`.
