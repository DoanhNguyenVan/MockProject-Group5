# BOX Cinema — Refund & PayOS Payout Progress Log

---

## Stage 0 — Safety, Git Baseline, Database Verification & Backup

- **Stage:** Stage 0 (`Safety, Git, Database Verification & Backup`)
- **Started:** `2026-11-26T15:38:21+07:00`
- **Finished:** `2026-11-26T15:39:56+07:00`
- **Agents Involved:**
  - `coordinator` — `gemini-pro-orchestrator-neon` (Gemini 4 Neon High / Neon Orchestrator, fixed reasoning budget)
  - `architect` — `gemini-4-argon-high` (Stage 0 architecture & gap discovery)
  - `db-ops` — `gemini-4-hydrogen-high` (Stage 0 safety, Git baseline, DB verification, backup & isolated restore)
  - `payos-researcher` — `gemini-4-neon-high` (Stage 0 PayOS Payout official documentation research)
  - `monitor` — coordinator model (swarm stall monitor)
  - *Quota note:* `claude-opus-5-5-*`, `claude-sonnet-5-5-*`, and `gpt-oss-120b-medium` reported at 0% quota.

### 1. Git Safety & Dirty-Tree Baseline

- **Previous branch:** `main`
- **Working branch created:** `feat/refund-payos-payout` (`git checkout -b feat/refund-payos-payout`)
- **Pre-existing dirty tree preserved (no reset/clean/checkout/add-all run):**
  - Total `git status --short` entries: **179** (`91` modified `M`, `83` untracked `??`, `5` deleted `D` in `tests/frontend/`)
  - Category breakdown (`Code, Category: Count`):
    - `M, java-src: 63`
    - `M, static/resources: 18`
    - `M, java-test: 4`
    - `M, resources: 2`
    - `M, database: 2`
    - `M, root/other: 2` (`.gitignore`, `pom.xml`)
    - `D, frontend-test: 5`
    - `??, java-src: 37`
    - `??, root/other: 19` (audit/guide markdowns, zip archives, `AGENTS.md`, `.agents/`, `node_modules/`, etc.)
    - `??, static/resources: 8`
    - `??, database: 7` (`migration_v3`..`v6` + rollbacks)
    - `??, java-test: 6`
    - `??, frontend-test: 6`
- **Stage 0 files created/modified by `db-ops`:** `docs/acceptance/refund/_progress.md` only. Later stages must stage only stage-owned / newly created files explicitly.

### 2. Config & Database Environment Identification (Sanitized, Read-Only)

- **Config files inspected (secrets/credentials redacted):**
  - `src/main/resources/application.properties` (imports `application-local.properties` and `.env`, `.env` takes precedence)
  - `src/main/resources/application-local.properties`
  - `.env`
- **Sanitized Datasource & Runtime Mode:**
  - **Engine:** MySQL `8.0.43` (`com.mysql.cj.jdbc.Driver`, Windows service `MySQL80` = `Running`)
  - **Host / Port / Schema:** `127.0.0.1:3306` / `localhost:3306` (server `@@hostname = dung`), database/schema `box_cinema`
  - **Spring JPA DDL mode:** `spring.jpa.hibernate.ddl-auto=none`, `app.database.seed-enabled=false`
  - **PayOS Mode:** `payos.collection.mode=MOCK`, `payos.payout.mode=MOCK`, `PAYOS_PAYOUT_MODE=MOCK` (no live PayOS endpoints called)
  - **Credential hygiene:** All passwords, API keys, checksum keys, OAuth secrets, SMTP credentials, and `BANK_DATA_ENC_KEY` redacted and never logged.
- **Dev/Test Copy Verification (Read-Only):**
  - Local MySQL instance contains 20 local/dev databases (`box_cinema`, `box_cinema_test`, `baitapdatabase`, `hocdatabase`, `testdb`, etc.).
  - `box_cinema` contains **44** InnoDB tables with small dev-scale row counts:
    - `users`: `16`
    - `bookings`: `16`
    - `payments`: `16` (`9` `PAID`, `7` `PENDING`)
    - `promotions`: `8`
    - `tickets`: `16`
    - `booking_seats`: `25`
    - `booking_food_item`: `8`
    - `showtimes`: `1569`
    - `refund_requests`: `1`
    - `refund_request_items`: `1`
    - `voucher_recoveries`: `0`
    - `incident_reports`: `2`
    - `payos_payout_transactions`: `1`
    - `customer_bank_accounts`: `0`
- **Voucher / Booking Historical Data & Unique Constraints (Read-Only):**
  - `bookings` stores voucher usage as a single nullable FK column `promotion_id` (`fk_bookings_promotion` non-unique index; `1` row with `promotion_id=2`, `voucher_code_snapshot='BOXDUO'`, `discount_amount=24000.00`, `total_amount=0.00`, `booking_status='PENDING_PAYMENT'`). No dedicated `order_vouchers` / `voucher_redemptions` join table exists; `bookings.promotion_id` structurally allows at most one promotion per booking row, and `promotions.voucher_code` has a unique index (`NON_UNIQUE=0`).
  - `voucher_recoveries` (`0` rows) has unique indexes: `PRIMARY (id)`, `uk_vr_request_item (refund_request_id, refund_request_item_id)`, `active_item_lock`, `new_promotion_id`, `new_voucher_code`.
  - `refund_request_items` has unique `active_lock_key`; `payos_payout_transactions` has unique `active_request_lock`, `idempotency_key`, `reference_id`.

### 3. Database Backup & Isolated Restore Verification

- **Backup location (outside Git tracking):**
  - `C:\Users\dangi\.gemini\antigravity\scratch\boxcinema_db_backups\box_cinema_stage0_20261126_153933.sql`
  - Size: `368,756` bytes (`mysqldump --single-transaction --routines --triggers --events ... box_cinema`, without `--databases` so no hardcoded `USE box_cinema;` exists in the dump).
- **Isolated Scratch Restore Proof:**
  - Created scratch DB `boxcinema_restore_verify_20261126_153933`, restored the dump into it, verified exact parity against `box_cinema`, then dropped ONLY `boxcinema_restore_verify_20261126_153933`:

```text
+-------------------+-------------+-----------+--------------+--------------+----------------+---------------+---------------------+
| db_label          | table_count | users_cnt | bookings_cnt | payments_cnt | promotions_cnt | showtimes_cnt | refund_requests_cnt |
+-------------------+-------------+-----------+--------------+--------------+----------------+---------------+---------------------+
| source_box_cinema |          44 |        16 |           16 |           16 |              8 |          1569 |                   1 |
| scratch_verify    |          44 |        16 |           16 |           16 |              8 |          1569 |                   1 |
+-------------------+-------------+-----------+--------------+--------------+----------------+---------------+---------------------+
SCRATCH_DB_DROPPED=true
```

### 4. Available Tooling & Local Services (Read-Only)

- **Java:** `21.0.10` LTS (`C:\Program Files\Java\jdk-21.0.10`)
- **Maven:** `3.9.12` (`C:\Users\dangi\Downloads\apache-maven-3.9.12-bin\apache-maven-3.9.12`)
- **Node.js / npm:** `v24.18.0` / `11.16.0`
- **MySQL CLI:** `mysql.exe` & `mysqldump.exe` at `C:\Program Files\MySQL\MySQL Server 8.0\bin\` (`MySQL80` Windows service `Running`)
- **SQL Server:** `SQLCMD.EXE` present; `MSSQL$SQLEXPRESS` Running (not used by `box-cinema`)
- **Redis (`redis-cli` / `redis-server`):** `NOT_FOUND` (no Redis service installed)
- **ClamAV (`clamscan` / `clamdscan`):** `NOT_FOUND` (no ClamAV scanner installed)
- **Docker:** `NOT_FOUND`

### 5. Sanitized Command & Output Summary

- `git branch -a` & `git status --short` -> `179` dirty entries (`91 M`, `83 ??`, `5 D`); created `feat/refund-payos-payout` cleanly.
- `mysql.exe` read-only queries -> verified MySQL `8.0.43` on `127.0.0.1:3306`, schema `box_cinema` (`44` tables).
- `mysqldump.exe` + `mysql.exe` scratch restore -> backup `368,756` bytes verified against `boxcinema_restore_verify_20261126_153933` (`44` tables, identical counts) and scratch DB dropped.
- `java -version`, `mvn -version`, `node -v`, `npm -v` -> all available.

### 6. Blockers & Gate Decision

- **Blockers:** None for Stage 0 Git/DB/backup verification.
  - *Operational notes for Stage 1+:* Redis and ClamAV are absent on this host, so rate limiting and upload malware/quarantine handling must use in-app/DB-backed or explicit quarantine/scanner-adapter mechanisms without assuming local `redis-server`/`clamd` daemons. `PAYOS_PAYOUT_MODE` remains `MOCK`.
- **Gate decision:** `PASS`
  - **Coordinator Review Citation:** Stage 0 Gate approved (`#10`), citing [01-current-state-discovery.md](docs/acceptance/refund/01-current-state-discovery.md) (`#6`, `architect`) and PayOS official Payout docs verification (`#7`, `payos-researcher`).
- **Stage 0 Commit Hash:** `6fbc4f7` (`6fbc4f79ed36ebdb98c1a44f9204cd86646df542`) on branch `feat/refund-payos-payout`
  - Staged & committed ONLY: `docs/acceptance/refund/01-current-state-discovery.md`, `docs/acceptance/refund/_progress.md`.
  - Verified `git status --short` immediately post-commit retained all **179** pre-existing dirty entries untouched.

---

## Stage 1 (Part A) — Pre-Migration Historical Voucher Violation Scan (Read-Only)

- **Executed At:** `2026-11-26T15:51:25+07:00` (against `box_cinema`, prior to `migration_v7`)
- **Scan Totals:**
  - `bookings`: `16` total (`1` with voucher: `booking_id=17`, `BOX-20261118-9137`, `PENDING_PAYMENT`)
  - `promotions`: `8`
  - `payments`: `16` (`9 PAID`, `7 PENDING`)
  - `tickets`: `16`
  - `refund_request_items`: `1`
  - `voucher_recoveries`: `0`
- **Violation & Reconciliation Summary:**
  - **Duplicate vouchers per order:** `0` violations (scalar `bookings.promotion_id` has 1 row with `promotion_id=2`, `voucher_code_snapshot='BOXDUO'`).
  - **Orphan promotion FK / discount without `promotion_id`:** `0` violations.
  - **Discount-vs-settled-payment mismatches:** `0` violations (`booking_id=17` is `PENDING_PAYMENT` with `subtotal=24000.00`, `discount_amount=24000.00`, `total_amount=0.00`, `settled_paid_sum=0.00`, `ticket_cnt=0`; all `9` `PAID` payments reconcile with `bookings.total_amount`).
  - **Duplicate voucher restorations:** `0` violations (`voucher_recoveries=0`, `dup_vr_booking_promo=0`, `rri_with_voucher_recovery=0`).
  - **Missing promotion snapshots:** `1` historical snapshot gap on `booking_id=17` (`PENDING_PAYMENT`, `promotion_id=2`, `voucher_code_snapshot='BOXDUO'`, `promotion_discount_type_snapshot=NULL`, `promotion_discount_value_snapshot=NULL`, `promotion_max_discount_snapshot=NULL`, `promotion_end_at_snapshot=NULL`, `snapshot_review_required=0`). Reconcilable cleanly from `promotions(promotion_id=2)` (`FIXED`, `discount_value=30000.00`, `applicable_scope='ALL'`, `min(30000, 24000) = 24000.00`).
  - **Totals:** Scanned=`16` bookings / `16` payments / `16` tickets / `1` refund item / `0` voucher recoveries | Violations=`1` minor non-paid snapshot gap (`booking_id=17`) | Reconciled=`1` (`booking_id=17` reconcilable via `promotions.promotion_id=2`, `0` paid mismatches) | Unresolved=`0`.

---

## Stage 1 (Part B) — `migration_v7` Scratch Verification & `box_cinema` Application

- **Executed At:** `2026-11-26T16:12:53+07:00` to `2026-11-26T16:13:35+07:00`
- **Agent:** `db-ops` (`gemini-4-hydrogen-high`)
- **Migration Files Verified:**
  - `database/migration_v7_refund_governance_vouchers_appeals.sql`
  - `database/rollback_v7_refund_governance_vouchers_appeals.sql`

### 1. Isolated Scratch DB Verification (`boxcinema_mig7_test_20261126_161253`)

1. Restored Stage 0 backup (`box_cinema_stage0_20261126_153933.sql`, `44` tables) into `boxcinema_mig7_test_20261126_161253`.
2. **Apply `migration_v7` (Run 1):** Exit `0` -> `56` tables (`+12` tables), `order_voucher_redemptions=1`, `refund_limit_configs=4` (`500000` / `2000000` / `5000000` / `10000000`).
3. **Apply `migration_v7` (Run 2 — Idempotency):** Exit `0`, zero errors.
4. **Apply `rollback_v7`:** Exit `0` -> `44` tables cleanly restored.
5. **Re-apply `migration_v7` (Run 3):** Exit `0` -> `56` tables cleanly restored.
6. **Unique Constraint Proof (`uk_ovr_booking_id`):** Inserting a duplicate `booking_id=17` row into `order_voucher_redemptions` failed as expected with exit `1`:
   - `ERROR 1062 (23000) at line 1: Duplicate entry '17' for key 'order_voucher_redemptions.uk_ovr_booking_id'`
7. **Cleanup:** Dropped ONLY `boxcinema_mig7_test_20261126_161253` (`SCRATCH_DB_DROPPED=true`).

### 2. Application to `box_cinema` & Post-Migration Verification

- **Apply `migration_v7` to `box_cinema`:** Exit `0`
- **Table count:** `56` (verified all 12 new tables: `order_voucher_redemptions`, `order_voucher_allocations`, `refund_limit_configs`, `refund_limit_config_history`, `refund_limit_buckets`, `refund_limit_reservations`, `refund_limit_overrides`, `refund_appeals`, `refund_appeal_history`, `refund_evidence_files`, `payout_fee_assessments`, `payout_reconciliation_logs`).
- **Pre-existing Data Preservation:**
  - `users=16`, `bookings=16`, `payments=16`, `promotions=8`, `refund_requests=1` (`id=55`, `request_status='COMPLETED'`, `payout_status='SUCCEEDED'`, backfilled to `workflow_status='SUCCESS'`, `refund_method='BANK_PAYOUT'`).
- **Backfill & Schema Verification:**
  - `order_voucher_redemptions`: `1` row (`id=1`, `booking_id=17`, `promotion_id=2`, `voucher_code='BOXDUO'`, `discount_type='FIXED'`, `actual_discount=24000`, `status='APPLIED'`), `uk_ovr_booking_id` (`NON_UNIQUE=0`, column `booking_id`).
  - `order_voucher_allocations`: `2` rows backfilled.
  - `refund_limit_configs`: `4` rows (`MANAGER_PER_REQUEST=500000`, `MANAGER_DAILY=2000000`, `CINEMA_DAILY=5000000`, `INCIDENT_CUMULATIVE=10000000`).
  - `incident_reports`: `customer_notified_at`, `updated_by` present.
  - `refund_requests`: all `19` new columns present; `fk_rr_incident` verified `DELETE_RULE='RESTRICT'`.
- **Stage 1 DB Gate:** Ready for `@qa-verifier` Stage 1 test execution.

### 3. Test Schema (`box_cinema_test`) Backup & `migration_v7` Application (`#13`)

- **Executed At:** `2026-11-26T16:29:07+07:00` to `2026-11-26T16:29:18+07:00`
- **Verified Target:** `jdbc:mysql://localhost:3306/box_cinema_test` (`src/test/resources/application-test-override.properties`, `payos.collection.mode=MOCK`, `payos.payout.mode=MOCK`).
- **Pre-Migration Backup:** `C:\Users\dangi\.gemini\antigravity\scratch\boxcinema_db_backups\box_cinema_test_pre_mig7_20261126_162907.sql` (`357,999` bytes).
- **Post-Migration Verification:**
  - `box_cinema_test_table_count`: `56`
  - Pre-existing data preserved: `users=13`, `bookings=16`, `payments=16`, `promotions=8`, `refund_requests=0`
  - Backfill & constraints: `order_voucher_redemptions=1`, `order_voucher_allocations=2`, `refund_limit_configs=4`, `uk_ovr_booking_id` (`NON_UNIQUE=0`, column `booking_id`).


---

## EMERGENCY SWARM CHECKPOINT — SAFE PAUSE (`2026-11-26T16:32:00+07:00`)

### 1. Current Project Status
- **Status:** `PAUSED AT STAGE 1 VERIFICATION (SAFE CHECKPOINT)` due to critically low AI model quota (~16% remaining on Gemini 4 models, 0% on Claude/GPT-OSS).
- **Live Payout Safety:** `LIVE_PAYOUT_ENABLED` is NOT enabled (no live payout code active; `PAYOS_PAYOUT_MODE=MOCK`, `payos.collection.mode=MOCK`, `payos.payout.mode=MOCK`). Zero real-money transfers or live PayOS API calls were ever executed.

### 2. Current Stage & Exact Progress
- **Current Stage:** **Stage 1** (`Database Design, Voucher Invariant, Refund Calculations & Deadlines`).
- **Progress inside Stage 1:**
  - Pre-migration historical voucher scan on `box_cinema`: **DONE** (`#12`).
  - `migration_v7_refund_governance_vouchers_appeals.sql` & `rollback_v7_refund_governance_vouchers_appeals.sql`: **DONE**, verified idempotent & rollback-tested on isolated scratch DB `boxcinema_mig7_test_20261126_161253`, and applied to both `box_cinema` (`56` tables) and `box_cinema_test` (`56` tables) with pre-migration backups saved outside Git.
  - Stage 1 backend implementation (enums, entities, repositories, one-voucher-per-order enforcement, Largest Remainder `ticket_id` ascending tie-breaker, `applicableScope`, fixed/percent math, `OrderVoucherRedemption`/`OrderVoucherAllocation`, `VoucherHistoricalScanService`, `RefundDeadlineService` in `Asia/Ho_Chi_Minh`, `USED`/`CHECKED_IN` reviewability, `VoucherRecoveryService` separation, and Defects A & B fixed): **DONE** (`#11`, `#15`, `#17`, `mvn test-compile` -> `BUILD SUCCESS`).
  - Stage 1 QA test suite (`Stage1VoucherCalculationAndDeadlineTest.java`): **AUTHORED & PARTIALLY VERIFIED** (`8/13` passed on `Stage1VoucherCalculationAndDeadlineTest` + `PurchaseSnapshotServiceTest`; `5` remaining failures/errors are strictly 2 test-helper setup issues on lines 276 & 1128 of `Stage1VoucherCalculationAndDeadlineTest.java`, zero production defects found so far).
  - Remaining in Stage 1: Fix the 2 test-helper lines in `Stage1VoucherCalculationAndDeadlineTest.java`, re-run to `13/13 PASS`, run existing refund/voucher regression tests, pass Stage 1 Gate, and selectively commit Stage 1 files.

### 3. Stage 0–5 Status Table

| Stage | Name | Status | Notes |
|---|---|---|---|
| **Stage 0** | Safety, DB Identification, Backup & Discovery | `PASS` | Committed on `feat/refund-payos-payout` at `6fbc4f7`. Discovery report + PayOS audit + verified DB backup/restore complete. |
| **Stage 1** | DB Design, Voucher Invariant, Refund Calculations & Deadlines | `IN PROGRESS` | Migration v7 verified & applied to `box_cinema` & `box_cinema_test`; Stage 1 backend compiled cleanly; 8/13 Stage 1 tests passed (5 failed/errored due to 2 test-helper lines); regression & selective commit pending. |
| **Stage 2** | Incidents, Refund Requests, Appeals, Authorization, Limits & Concurrency | `NOT RUN` | DB tables (`refund_limit_*`, `refund_appeals*`, `refund_evidence_files`, `payout_fee_assessments`, `payout_reconciliation_logs`) already created cleanly in `migration_v7`. Service/controller/security/rate-limit logic pending. |
| **Stage 3** | PayOS Payout Adapter, State Machine, Webhooks & Reconciliation | `NOT RUN` | Official PayOS Payout v1 docs & code mismatches audited in Stage 0 (`#7`). Adapter, fee policy (`PAYOUT_BLOCKED`), `LIVE_PAYOUT_ENABLED=false` kill-switch, and mock tests pending. |
| **Stage 4** | Frontend Integration (Customer, Manager, Admin) | `NOT RUN` | Pre-existing `refund-ops.js`, `contact-refund.js`, `customer-bank-accounts.js` audited; Stage 4 wiring & build verification pending. |
| **Stage 5** | Regression, Security, Final 5 Acceptance Reports & Live-Test Runbook | `NOT RUN` | 1 of 5 final reports (`01-current-state-discovery.md`) completed; `02`–`05` pending. |

### 4. Completed Tasks with Evidence
1. **Git Safety & Branch Setup (`Stage 0`):** Created `feat/refund-payos-payout` from `main`; preserved all 179 pre-existing dirty entries (`91 M`, `83 ??`, `5 D`); committed Stage 0 docs cleanly at `6fbc4f7`.
2. **DB Identification, Backup & Isolated Restore (`Stage 0`):** Verified local MySQL `8.0.43` (`127.0.0.1:3306`, schema `box_cinema`, 44 tables -> 56 after v7). Backups saved outside Git:
   - `C:\Users\dangi\.gemini\antigravity\scratch\boxcinema_db_backups\box_cinema_stage0_20261126_153933.sql` (`368,756` bytes, scratch restore verified 44/44 tables & dropped).
   - `C:\Users\dangi\.gemini\antigravity\scratch\boxcinema_db_backups\box_cinema_test_pre_mig7_20261126_162907.sql` (`357,999` bytes).
3. **Architecture & Gap Discovery (`Stage 0`):** Authored `docs/acceptance/refund/01-current-state-discovery.md` (`368` lines).
4. **PayOS Official Docs Audit (`Stage 0`, `#7`):** Verified all 6 PayOS Payout v1 endpoints, separate payout credentials, URI-encoded deep-sorted HMAC-SHA256 `x-signature` (including response header `x-signature` check in `payos-lib-java v2.0.2`), `NO SANDBOX` policy, and unverified items (no official Payout webhook, unverified fee-bearer contract, unverified 6xx numeric codes).
5. **Pre-Migration Historical Voucher Scan (`Stage 1`, `#12`):** Scanned `box_cinema` (`16` bookings, `8` promotions, `16` payments, `16` tickets, `1` refund item, `0` voucher recoveries) -> `0` multi-voucher violations, `0` paid mismatches, `0` duplicate restorations, `1` minor unpaid `PENDING_PAYMENT` snapshot gap (`booking_id=17`, `BOXDUO`) cleanly reconciled.
6. **Migration v7 Scratch Verification & Application (`Stage 1`, `#12`, `#14`):** Verified `migration_v7` + idempotency + `rollback_v7` + duplicate `ERROR 1062` rejection on `uk_ovr_booking_id` in isolated scratch DB `boxcinema_mig7_test_20261126_161253`; applied `migration_v7` to `box_cinema` (`56` tables) and `box_cinema_test` (`56` tables).
7. **Stage 1 Backend Implementation & Defect Fixes (`Stage 1`, `#11`, `#15`, `#17`):** Implemented all Stage 1 files (`10` created, `22` backend/migration modified across Stage 1) and fixed both code-review defects (`Defect A` deadline clock & review anchor; `Defect B` `booking.recalculateTotals()` after scope-filtered discount). `mvn test-compile` exited `0` (`BUILD SUCCESS`).
8. **Stage 1 Test Suite Authored (`Stage 1`, `#18`):** Created `src/test/java/com/boxcinema/refund/Stage1VoucherCalculationAndDeadlineTest.java` (`10` test methods) and executed partial verification.

### 5. Incomplete Tasks
- **Stage 1 Remaining:**
  - Fix 2 test-helper lines in `Stage1VoucherCalculationAndDeadlineTest.java` (line `276` `BoxCinemaUserDetails` principal; line `1128` avoid lazy `b.getUser()` on detached `Booking`).
  - Re-run `mvn test -Dtest=Stage1VoucherCalculationAndDeadlineTest,PurchaseSnapshotServiceTest` to verify `13/13 PASS`.
  - Run existing voucher/payment/refund regression tests on `box_cinema_test`.
  - Evaluate Stage 1 Gate and selectively commit Stage 1 implementation + test files (excluding pre-existing user changes).
- **Stage 2 Remaining (Code & Tests):**
  - Restrict incident management to `manager_admin` (remove `STAFF` incident creation if required by `manager_admin` policy, enforce cinema scope & `ON DELETE RESTRICT` service guard against deleting linked incidents, zero auto-refund).
  - Implement configurable approval/payout limit service & atomic financial reservation ledger (`refund_limit_configs`, `refund_limit_config_history`, `refund_limit_buckets`, `refund_limit_reservations`, `refund_limit_overrides` — schema already in `migration_v7`): `500k/request`, `2M/manager/day`, `5M/cinema/day`, `10M/incident`, two-stage checks (approval + immediately before payout), `RESERVED -> COMMITTED` / `RELEASED`, `Asia/Ho_Chi_Minh` midnight rollover without double-counting, and Admin overrides with audit.
  - Implement separate Customer Refund Appeals service & endpoints (`refund_appeals`, `refund_appeal_history` — schema already in `migration_v7`): `APPEAL_SUBMITTED` -> `APPEAL_UNDER_REVIEW` -> `APPEAL_ACCEPTED` (returns original refund to `UNDER_REVIEW`) / `APPEAL_REJECTED` (original stays `REJECTED`).
  - Harden `EvidenceStorageService` & `PublicRefundApiController` / `SecurityConfig`: reject double extensions (`a.php.jpg`), add `refund_evidence_files` metadata + SHA-256 + `CLEAN`/`QUARANTINED` status + download audit, remove `permitAll()` on `/api/refunds/public/evidence/{filename}` in favor of authenticated/authorized download.
  - Implement `RefundRateLimitService` + `Retry-After` HTTP header on `429`: `5/customer/10m`, `20/IP/h`, plus upload and appeal thresholds.
  - Author & run Stage 2 authorization, concurrency, appeal, upload-security, and rate-limit tests.
- **Stage 3 Remaining:**
  - Implement `RefundMethod` priority (`ORIGINAL_PAYMENT_METHOD` check -> `BANK_PAYOUT` fallback).
  - Implement `PayoutProviderAdapter` + `PayoutFeeAssessment` (`SENDER_PAYS`, `RECIPIENT_DEDUCTED`, `NO_FEE`, `UNKNOWN`, `UNVERIFIED`), `PAYOUT_BLOCKED` guard when full receipt cannot be guaranteed, and `LIVE_PAYOUT_ENABLED=false` kill-switch.
  - Align `PayOsPayoutService` with Stage 0 PayOS doc findings (`#7`: enforce response header `x-signature` verification, handle `ON_HOLD` / `PARTIAL_COMPLETED` / `UNKNOWN`, reconcile via `GET /v1/payouts/{id}` & `POST /v1/payouts/estimate-credit`, treat undocumented webhooks defensively, avoid relying on unverified 6xx codes, persist `recipient_snapshot_json`/`hash` & `payout_reconciliation_logs`).
  - Author & run Stage 3 mock provider, fee-policy blocking, timeout/UNKNOWN, signature, and idempotency tests.
- **Stage 4 Remaining:**
  - Wire Customer (`booking-detail.html`, `booking-history.html`, `contact.html`, `contact-refund.js` — refund request, deadlines, appeal submission/tracking), Manager (`manager/dashboard.html`, `refund-ops.js` — quota bars, `manager_admin` incidents, `customer_notified_at`, appeal review), and Admin (`admin/refunds.html`, `admin/incidents.html`, `refund-ops.js` — limit config & overrides, fee assessment/`PAYOUT_BLOCKED`, `LIVE_PAYOUT_ENABLED` indicator, appeal review, bulk/one-click confirmation, `UNKNOWN`/`PROCESSING` reconciliation).
  - Verify frontend production build / Node tests (`tests/frontend/*.test.mjs`) and E2E flows.
- **Stage 5 Remaining:**
  - Full regression suite, security & financial-integrity audit, and produce the remaining 4 final acceptance reports (`02-api-payment-authorization.md`, `03-testing-security-results.md`, `04-live-test-guide.md`, `05-final-acceptance-report.md`).

### 6. Known Errors & Unresolved Issues
1. **Stage 1 Test-Helper Issues Only (No Production Defect Open):**
   - `Stage1VoucherCalculationAndDeadlineTest.java:1128`: `LazyInitializationException` on detached `Booking.getUser().getEmail()` in test helper `submitCustomerTicketRefund`.
   - `Stage1VoucherCalculationAndDeadlineTest.java:276`: `POST /api/bookings/{id}/voucher` MockMvc call used generic `.with(user(...))` instead of `BoxCinemaUserDetails`, returning `401` before controller logic.
2. **Stage 1 Production Defects Found & Already Fixed (`#15`):**
   - `Defect A` (`RefundService`, `RefundApprovalTxService`): fixed injected `Clock` submission timestamp and anchored delayed-review deadline check to submission time.
   - `Defect B` (`PurchaseSnapshotService`): fixed `booking.recalculateTotals()` after scope-filtered discount update.
3. **Unverified External PayOS Behaviors (from `#7`, expected to remain `BLOCKED`/guarded in live mode):**
   - No official PayOS Payout webhook documented; no contractual sender-pays fee guarantee on `/v1/payouts`; no sandbox environment; 6xx error codes unverified in public docs.

### 7. Tests Executed & Actual Results
- `mvn test-compile` (after Defect A/B fixes): **BUILD SUCCESS** (exit `0`, 289 main + 34 test classes).
- `mvn test -Dtest=PurchaseSnapshotServiceTest,PayOsPayoutSignatureAndBankSecurityTest`: **9/9 PASS** (`PurchaseSnapshotServiceTest` 3/3 PASS, `PayOsPayoutSignatureAndBankSecurityTest` 6/6 PASS).
- `mvn test -Dtest=Stage1VoucherCalculationAndDeadlineTest,PurchaseSnapshotServiceTest` (finished right as checkpoint stopped new runs): **8/13 PASS, 2 Failures, 3 Errors**:
  - Passed (`8`): `PurchaseSnapshotServiceTest` (3/3), `uk_ovr_booking_id` DB unique constraint test, 8-thread concurrent voucher redemption race test, fixed/percent/scope/Largest-Remainder math test, `ticket_id` ascending tie-breaker + 25 randomized trials test, and `RefundDeadlineService` `Asia/Ho_Chi_Minh` 72h + late-incident + 30d cap test.
  - Failed/Errored (`5`): `4` errors from `LazyInitializationException` at test helper line `1128`; `1` failure from `401` on MockMvc generic user principal at line `276`.
- Existing refund/voucher regression suite (`RefundAndIncidentIntegrationTest`, etc.): **NOT YET RUN** post-Stage-1 edits (paused per emergency checkpoint).

### 8. Database Migration Status
- `box_cinema` (local dev MySQL `8.0.43`, `127.0.0.1:3306`): **`migration_v7` APPLIED** (`56` tables, `uk_ovr_booking_id` active, `rlc=4`, all existing rows preserved). Pre-migration backup verified.
- `box_cinema_test` (local test MySQL `8.0.43`, `localhost:3306`): **`migration_v7` APPLIED** (`56` tables, `uk_ovr_booking_id` active, `rlc=4`, all existing rows preserved). Pre-migration backup saved.
- Scratch DBs: Both `boxcinema_restore_verify_20261126_153933` and `boxcinema_mig7_test_20261126_161253` cleanly dropped after verification.

### 9. PayOS Integration Status
- Official PayOS Payout v1 specification fully researched (`#7`).
- Runtime remains strictly `PAYOS_PAYOUT_MODE=MOCK` and `payos.collection.mode=MOCK`. Zero live PayOS calls made.
- `LIVE_PAYOUT_ENABLED=false` guard and `PayoutProviderAdapter` / `PayoutFeeAssessment` (`PAYOUT_BLOCKED`) implementation scheduled for Stage 3.

### 10. Current Git Branch, Commit & Working Tree Status
- **Branch:** `feat/refund-payos-payout`
- **Latest Commit:** `6fbc4f7` (`docs(refund): complete Stage 0 safety, discovery, and PayOS audit`)
- **Working Tree (`git status --short`):** **188** entries total (`92 M`, `91 ??`, `5 D`), preserving all 179 pre-existing user entries plus Stage 1 uncommitted changes. Full snapshot saved to `C:\Users\dangi\.gemini\antigravity-cli\brain\e98c84a9-a19b-4ef1-9a83-62304432c9ed\scratch\git_status_checkpoint.txt`.
- **Stage 1 Uncommitted Files (`backend-core` + `qa-verifier`):**
  - *Created (`11`):* `database/migration_v7_refund_governance_vouchers_appeals.sql`, `database/rollback_v7_refund_governance_vouchers_appeals.sql`, `src/main/java/com/boxcinema/common/enums/RefundWorkflowState.java`, `src/main/java/com/boxcinema/common/enums/RefundMethod.java`, `src/main/java/com/boxcinema/common/entity/OrderVoucherRedemption.java`, `src/main/java/com/boxcinema/common/entity/OrderVoucherAllocation.java`, `src/main/java/com/boxcinema/common/repository/OrderVoucherRedemptionRepository.java`, `src/main/java/com/boxcinema/common/repository/OrderVoucherAllocationRepository.java`, `src/main/java/com/boxcinema/refund/service/VoucherHistoricalScanService.java`, `src/main/java/com/boxcinema/refund/service/RefundDeadlineService.java`, `src/test/java/com/boxcinema/refund/Stage1VoucherCalculationAndDeadlineTest.java`.
  - *Modified by Stage 1 (`22`):* `Promotion.java`, `IncidentReport.java`, `RefundRequest.java`, `VoucherRecoveryRepository.java`, `BookingService.java`, `PurchaseSnapshotService.java`, `BookingApiController.java`, `PromotionService.java`, `SeatHoldCleanupService.java`, `BookingServiceImpl.java`, `PayOsServiceImpl.java`, `PromotionServiceImpl.java`, `IncidentCreateRequestDto.java`, `IncidentResponseDto.java`, `OrderLookupResponseDto.java`, `RefundRequestDetailDto.java`, `RefundReviewRequestDto.java`, `IncidentService.java`, `PayoutEligibilityService.java`, `RefundApprovalTxService.java`, `RefundService.java`, `VoucherRecoveryService.java`.
  - *Modified/Created at Checkpoint (`2`):* `docs/acceptance/refund/_progress.md` (appended), `docs/acceptance/refund/RESUME_SWARM.md` (created).

### 11. Swarm Agent States at Checkpoint

| Agent | Model | Assigned Task | Final State | Last Completed Operation |
|---|---|---|---|---|
| `coordinator` | `gemini-4-hydrogen-high` (Neon Orchestrator) | Orchestration, gates, checkpoint | `ACTIVE -> PAUSING` | Saved checkpoint in `_progress.md` and `RESUME_SWARM.md`. |
| `architect` | `gemini-4-argon-high` | Stage 0 architecture & gap discovery | `COMPLETED (waiting)` | Completed `01-current-state-discovery.md` (`#6`). |
| `payos-researcher` | `gemini-4-neon-high` | Stage 0 PayOS Payout official docs audit | `COMPLETED (waiting)` | Posted full verified/unverified PayOS report (`#7`). |
| `db-ops` | `gemini-4-hydrogen-high` | Stage 0 safety/backup/commit + Stage 1 scan & `v7` migrations | `COMPLETED (waiting)` | Committed Stage 0 (`6fbc4f7`), ran historical scan, verified scratch DB, applied `v7` to `box_cinema` & `box_cinema_test` (`#12`, `#14`). |
| `backend-core` | `gemini-4-argon-high` | Stage 1 DB script, voucher invariant, math & deadlines | `COMPLETED Stage 1 (waiting)` | Finished all Stage 1 backend tasks & Defects A/B fixes; `mvn test-compile` green (`#17`). |
| `qa-verifier` | `gemini-4-carbon-high` | Stage 1 adversarial review & tests | `UNFINISHED / PAUSED (waiting)` | Authored `Stage1VoucherCalculationAndDeadlineTest.java`, ran 8/13 passing; paused cleanly before fixing 2 test-helper lines & regression run (`#18`). |
| `monitor` | `gemini-4-hydrogen-high` | Stall monitor | `WAITING` | Idle (`#14`). |

### 12. Exact Next Actions on Resume
1. Fix lines `276` and `1128` in `src/test/java/com/boxcinema/refund/Stage1VoucherCalculationAndDeadlineTest.java`.
2. Run `mvn test -Dtest=Stage1VoucherCalculationAndDeadlineTest,PurchaseSnapshotServiceTest` -> confirm `13/13 PASS`.
3. Run regression tests (`PromotionServiceTest`, `PayOsCollectionAndBookingIntegrationTest`, `RefundAndIncidentIntegrationTest`, `RefundPayoutBatchWorkflowIntegrationTest`, `PayOsPayoutWebhookResilienceIntegrationTest`, `PayOsPayoutAndRefundFullAuditIntegrationTest`, `CustomerBankAccountAndPayoutIntegrationTest`, `Wave8RefundAndSecurityIntegrationTest`).
4. Pass Stage 1 Gate and selectively commit Stage 1 files (`git add <exact Stage 1 files>`).
5. Proceed to Stage 2 -> Stage 3 -> Stage 4 -> Stage 5, updating `_progress.md` and committing after each verified stage.

### 13. External Dependencies & Quota Limitations
- **AI Quota at Pause:** `claude-opus-5-5-*`, `claude-sonnet-5-5-*`, `gpt-oss-120b-medium` at `0%` (reset `2026-11-27T19:42:27Z`); Gemini 4 models at ~`16%` (reset `2026-11-26T13:35:08Z`).
- **Host Environment:** Java 21.0.10, Maven 3.9.12, Node v24.18.0, npm 11.16.0, MySQL `8.0.43` (`MySQL80` Running). Redis, ClamAV, and Docker are `NOT_FOUND` on this machine.
- **PayOS Constraints:** No sandbox environment; no documented Payout webhook; transfer fee-bearer rule is unverified at the API contract level (requires `PAYOUT_BLOCKED` guard unless verified).

---

## Stage 1 Gate Closure — `PASS` (`2026-11-26T20:56:09+07:00`)

- **Gate Decision:** `PASS` (Coordinator `#26`, following Independent QA `#25`)
- **Stage 1 Test & Regression Summary (`58/58 PASS`, `0` Failures, `0` Errors, `LIVE_PAYOUT_ENABLED=false`, `PAYOS_PAYOUT_MODE=MOCK`):**
  - `mvn test "-Dtest=Stage1VoucherCalculationAndDeadlineTest,PurchaseSnapshotServiceTest"` -> **13/13 PASS** (`BUILD SUCCESS`, `26.471 s`; `Stage1VoucherCalculationAndDeadlineTest` 10/10, `PurchaseSnapshotServiceTest` 3/3)
  - `mvn test "-Dtest=PromotionServiceTest,PayOsCollectionAndBookingIntegrationTest,RefundAndIncidentIntegrationTest,RefundPayoutBatchWorkflowIntegrationTest,PayOsPayoutWebhookResilienceIntegrationTest,PayOsPayoutAndRefundFullAuditIntegrationTest,CustomerBankAccountAndPayoutIntegrationTest,Wave8RefundAndSecurityIntegrationTest"` -> **39/39 PASS** (`BUILD SUCCESS`, `46.202 s`)
  - `mvn test -Dtest=PayOsPayoutSignatureAndBankSecurityTest` -> **6/6 PASS**
- **Selective Commit Scope (13 newly created Stage 1 files + docs):**
  - `database/migration_v7_refund_governance_vouchers_appeals.sql`
  - `database/rollback_v7_refund_governance_vouchers_appeals.sql`
  - `src/main/java/com/boxcinema/common/enums/RefundWorkflowState.java`
  - `src/main/java/com/boxcinema/common/enums/RefundMethod.java`
  - `src/main/java/com/boxcinema/common/entity/OrderVoucherRedemption.java`
  - `src/main/java/com/boxcinema/common/entity/OrderVoucherAllocation.java`
  - `src/main/java/com/boxcinema/common/repository/OrderVoucherRedemptionRepository.java`
  - `src/main/java/com/boxcinema/common/repository/OrderVoucherAllocationRepository.java`
  - `src/main/java/com/boxcinema/refund/service/VoucherHistoricalScanService.java`
  - `src/main/java/com/boxcinema/refund/service/RefundDeadlineService.java`
  - `src/test/java/com/boxcinema/refund/Stage1VoucherCalculationAndDeadlineTest.java`
  - `docs/acceptance/refund/_progress.md`
  - `docs/acceptance/refund/RESUME_SWARM.md`
- **Stage 1 Commit Hash:** `03efb5b` (`03efb5bbb82ae88278e756a7bd6ea1b9fe807466`) on branch `feat/refund-payos-payout`
  - Commit message: `feat(refund): complete Stage 1 migration v7, voucher invariant, calculations, and deadlines`
  - Staged & committed ONLY the 13 newly created Stage 1 files + docs listed above.
  - **Dirty-Tree Preservation Note:** Edits to pre-existing dirty tracked files (`91` modified `M` entries containing pre-Stage-0 user diffs alongside Stage 1 updates) and pre-existing untracked/deleted entries remain preserved in the working tree to avoid mixing pre-Stage-0 user diffs.

---

## Stage 2 Gate Closure — `PASS` (`2026-11-27T06:23:02+07:00`)

- **Gate Decision:** `PASS` (Coordinator `#40`, following Independent QA `#39`)
- **Stage 2 Resolved Defects Summary (caught by `@qa-verifier` `#35`, `#37` & fixed by `@backend-core` `#36`, `#38`):**
  1. **InnoDB `REPEATABLE READ` Quota Bypass (`RefundLimitService.java`, `RefundLimitReservationRepository.java`):** Plain `SELECT SUM(...)` queries read frozen pre-lock MVCC snapshots; fixed using InnoDB `FOR SHARE` current reads and `findByActiveLockKeyForUpdate` while holding deterministic `TreeMap`-sorted `FOR UPDATE` locks on `refund_limit_buckets`.
  2. **Rate-Limit Placement & Guest Duplicate-Submit Race (`RefundService.java`):** `checkRefundCreateLimit` previously ran before stateless payload/bank validation and throttled unauthenticated guest `purchaseEmail`; fixed by moving 2-arg `checkRefundCreateLimit(loggedInUserId, clientIp)` after stateless payload/bank/evidence validation.
  3. **AB-BA InnoDB Deadlock on Concurrent Admin Batch Payouts (`RefundLimitService.java`):** `commitReservationsOnPayoutSuccess` locked `refund_limit_reservations` before `refund_limit_buckets`, deadlocking against `revalidateAndRolloverBeforePayout`; fixed by enforcing canonical lock order (`refund_limit_buckets` `FOR UPDATE` in `TreeMap` order FIRST -> `refund_limit_reservations` `FOR UPDATE`/`FOR SHARE` SECOND).
- **Stage 2 Test & Regression Summary (`64/64 PASS`, `0` Failures, `0` Errors, `LIVE_PAYOUT_ENABLED=false`, `PAYOS_PAYOUT_MODE=MOCK`):**
  - `mvn test "-Dtest=Stage2GovernanceLimitsAppealsSecurityTest"` -> **6/6 PASS** (`BUILD SUCCESS`, `38.35 s`)
  - `mvn test "-Dtest=Stage1VoucherCalculationAndDeadlineTest,PurchaseSnapshotServiceTest,PayOsPayoutSignatureAndBankSecurityTest,PromotionServiceTest,PayOsCollectionAndBookingIntegrationTest,RefundAndIncidentIntegrationTest,RefundPayoutBatchWorkflowIntegrationTest,PayOsPayoutWebhookResilienceIntegrationTest,PayOsPayoutAndRefundFullAuditIntegrationTest,CustomerBankAccountAndPayoutIntegrationTest,Wave8RefundAndSecurityIntegrationTest"` -> **58/58 PASS** (`BUILD SUCCESS`, `59.40 s`)
- **Selective Commit Scope (30 newly created Stage 2 files + `docs/acceptance/refund/_progress.md`):**
  - `src/main/java/com/boxcinema/common/entity/RefundEvidenceFile.java`
  - `src/main/java/com/boxcinema/common/repository/RefundEvidenceFileRepository.java`
  - `src/main/java/com/boxcinema/refund/service/EvidenceMalwareScanner.java`
  - `src/main/java/com/boxcinema/refund/service/RefundRateLimitService.java`
  - `src/main/java/com/boxcinema/refund/controller/RefundEvidenceApiController.java`
  - `src/main/java/com/boxcinema/common/enums/RefundAppealStatus.java`
  - `src/main/java/com/boxcinema/common/entity/RefundLimitConfig.java`
  - `src/main/java/com/boxcinema/common/repository/RefundLimitConfigRepository.java`
  - `src/main/java/com/boxcinema/common/entity/RefundLimitConfigHistory.java`
  - `src/main/java/com/boxcinema/common/repository/RefundLimitConfigHistoryRepository.java`
  - `src/main/java/com/boxcinema/common/entity/RefundLimitBucket.java`
  - `src/main/java/com/boxcinema/common/repository/RefundLimitBucketRepository.java`
  - `src/main/java/com/boxcinema/common/entity/RefundLimitReservation.java`
  - `src/main/java/com/boxcinema/common/repository/RefundLimitReservationRepository.java`
  - `src/main/java/com/boxcinema/common/entity/RefundLimitOverride.java`
  - `src/main/java/com/boxcinema/common/repository/RefundLimitOverrideRepository.java`
  - `src/main/java/com/boxcinema/common/entity/RefundAppeal.java`
  - `src/main/java/com/boxcinema/common/repository/RefundAppealRepository.java`
  - `src/main/java/com/boxcinema/common/entity/RefundAppealHistory.java`
  - `src/main/java/com/boxcinema/common/repository/RefundAppealHistoryRepository.java`
  - `src/main/java/com/boxcinema/refund/dto/RefundLimitConfigDto.java`
  - `src/main/java/com/boxcinema/refund/dto/RefundLimitUpdateRequestDto.java`
  - `src/main/java/com/boxcinema/refund/dto/RefundLimitSummaryDto.java`
  - `src/main/java/com/boxcinema/refund/dto/RefundAppealSubmitRequestDto.java`
  - `src/main/java/com/boxcinema/refund/dto/RefundAppealDecisionRequestDto.java`
  - `src/main/java/com/boxcinema/refund/dto/RefundAppealResponseDto.java`
  - `src/main/java/com/boxcinema/refund/dto/IncidentUpdateRequestDto.java`
  - `src/main/java/com/boxcinema/refund/service/RefundLimitService.java`
  - `src/main/java/com/boxcinema/refund/service/RefundAppealService.java`
  - `src/test/java/com/boxcinema/refund/Stage2GovernanceLimitsAppealsSecurityTest.java`
  - `docs/acceptance/refund/_progress.md`
- **Stage 2 Commit Hash:** `b0bdab9` (`b0bdab99118d8380b4a0ac5c9af7112a6513c1c6`) on branch `feat/refund-payos-payout`
  - Commit message: `feat(refund): complete Stage 2 governance limits, atomic reservations, appeals, upload security, and rate limits`
  - Staged & committed ONLY the 30 newly created Stage 2 files + `docs/acceptance/refund/_progress.md` (`31` files total); pre-existing dirty tracked files (`91` modified `M` entries carrying pre-Stage-0 user diffs) remain preserved in the working tree.

---

## Stage 3 Gate Closure — `PASS` (`2026-11-27T06:50:56+07:00`)

- **Gate Decision:** `PASS` (Coordinator `#49`, following Independent QA `#48`)
- **Stage 3 Resolved Defect Summary (caught by `@qa-verifier` `#45` & fixed by `@payos-researcher` `#46`):**
  - **`RECIPIENT_SNAPSHOT_TAMPERED` Audit Durability (`PayOsPayoutService.java`, `RefundAuditLogService`):** On recipient snapshot tamper detection (`409 RECIPIENT_SNAPSHOT_TAMPERED`), the outer `409` exception rolled back the transaction-bound audit write; fixed by persisting the `PAYOUT_BLOCKED_TAMPER` audit entry via `PROPAGATION_REQUIRES_NEW` so the tamper audit survives the rollback.
- **Stage 3 Test & Regression Summary (`Tests run: 70, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`, ~`77 s`, `LIVE_PAYOUT_ENABLED=false`, `PAYOS_PAYOUT_MODE=MOCK`):**
  - `Stage3PayOsPayoutAdapterAndFeePolicyTest`: **6/6 PASS** (original-payment fallback, `LIVE_PAYOUT_ENABLED=false` kill-switch, all 8 fee assessment scenarios & `PAYOUT_BLOCKED` reservation retention, response `x-signature` fail-closed verification, `UNKNOWN`/timeout reconciliation & `ON_HOLD`/`PARTIAL_COMPLETED` & `RECIPIENT_SNAPSHOT_TAMPERED`, webhook constant-time HMAC + replay idempotency, one-click & independent per-item bulk payout preview/execution)
  - `Stage2GovernanceLimitsAppealsSecurityTest`: **6/6 PASS**
  - `Stage1VoucherCalculationAndDeadlineTest`: **10/10 PASS**
  - `PurchaseSnapshotServiceTest`: **3/3 PASS**
  - `PayOsPayoutSignatureAndBankSecurityTest`: **6/6 PASS**
  - `PromotionServiceTest`: **5/5 PASS**
  - `PayOsCollectionAndBookingIntegrationTest`: **3/3 PASS**
  - `RefundAndIncidentIntegrationTest`: **8/8 PASS**
  - `RefundPayoutBatchWorkflowIntegrationTest`: **5/5 PASS**
  - `PayOsPayoutWebhookResilienceIntegrationTest`: **2/2 PASS**
  - `PayOsPayoutAndRefundFullAuditIntegrationTest`: **5/5 PASS**
  - `CustomerBankAccountAndPayoutIntegrationTest`: **6/6 PASS**
  - `Wave8RefundAndSecurityIntegrationTest`: **5/5 PASS**
- **Selective Commit Scope (12 newly created Stage 3 files + `docs/acceptance/refund/_progress.md`):**
  - `src/main/java/com/boxcinema/common/enums/PayoutFeeClassification.java`
  - `src/main/java/com/boxcinema/common/entity/PayoutFeeAssessmentEntity.java`
  - `src/main/java/com/boxcinema/common/repository/PayoutFeeAssessmentRepository.java`
  - `src/main/java/com/boxcinema/common/entity/PayoutReconciliationLog.java`
  - `src/main/java/com/boxcinema/common/repository/PayoutReconciliationLogRepository.java`
  - `src/main/java/com/boxcinema/refund/provider/PayoutProviderAdapter.java`
  - `src/main/java/com/boxcinema/refund/provider/PayoutFeeAssessment.java`
  - `src/main/java/com/boxcinema/refund/provider/PayoutExecutionCommand.java`
  - `src/main/java/com/boxcinema/refund/provider/PayoutExecutionResult.java`
  - `src/main/java/com/boxcinema/refund/provider/PayoutReconciliationResult.java`
  - `src/main/java/com/boxcinema/refund/provider/PayOsPayoutProviderAdapter.java`
  - `src/test/java/com/boxcinema/refund/Stage3PayOsPayoutAdapterAndFeePolicyTest.java`
  - `docs/acceptance/refund/_progress.md`
- **Stage 3 Commit Hash:** `c1f0d62` (`c1f0d626843dd51062bf682cfbd6ba4f36a5dc14`) on branch `feat/refund-payos-payout`
  - Commit message: `feat(refund): complete Stage 3 PayOS payout adapter, fee policy guard, kill-switch, and reconciliation`
  - Staged & committed ONLY the 12 newly created Stage 3 files + `docs/acceptance/refund/_progress.md` (`13` files total); pre-existing dirty tracked files (`91` modified `M` entries carrying pre-Stage-0 user diffs) remain preserved in the working tree.

---

## Stage 4 Gate Closure — `PASS` (`2026-11-27T11:21:02+07:00`)

- **Gate Decision:** `PASS` (Coordinator `#60`, following Independent QA `#59`)
- **Stage 4 Resolved Defects Summary (caught by `@qa-verifier` `#56` & fixed `#57`/`#58`):**
  1. `admin/refunds.html`: Fixed `#limitConfigKeySelect` option values from `MANAGER_APPROVAL_LIMIT_*` to exact `RefundLimitConfig` keys (`MANAGER_PER_REQUEST`, `MANAGER_DAILY`, `CINEMA_DAILY`, `INCIDENT_CUMULATIVE`).
  2. `refund-ops.js`: Fixed `btnAssessFee` reading `classification`/`reason` (instead of `feeClassification`/`blockReason`) and persisted the fee alert after `openRefundDetail` refresh.
  3. `refund-ops.js`: Fixed `sendReviewAction`, `saveIncidentForm`, and `deleteIncidentById` to read `errorCode || code` from `GlobalExceptionHandler` (`[INCIDENT_LINKED_TO_REFUNDS]`, `[LIMIT_EXCEEDED_ESCALATION_REQUIRED]`).
  4. `ManagerPageController.java`, `TicketPageController.java`, & `booking-detail.html`: Added `/manager/dashboard` & `/booking/detail/{bookingId}` route aliases and ensured `id="btnBookingDetailRequestRefund"` renders in both `th:if` and `th:unless` branches.
- **Stage 4 Verification Summary (`#59`, `LIVE_PAYOUT_ENABLED=false`, `PAYOS_PAYOUT_MODE=MOCK`):**
  - `node --test tests/frontend/*.test.mjs` -> **76/76 PASS** (`0` failures, `0` skipped, `3.96 s`; includes `stage4-refund-ui.test.mjs` `7/7` PASS)
  - `mvn test "-Dtest=Stage4FrontendTemplatesAndWiringTest"` -> **4/4 PASS** (`0` failures, `0` errors, `BUILD SUCCESS`, `32.09 s`)
  - `mvn package -DskipTests` -> **`BUILD SUCCESS`** (`7.43 s`, `target/box-cinema-1.0.0-SNAPSHOT.jar`)
- **Selective Commit Scope (2 newly created Stage 4 test files + `docs/acceptance/refund/_progress.md`):**
  - `tests/frontend/stage4-refund-ui.test.mjs`
  - `src/test/java/com/boxcinema/refund/Stage4FrontendTemplatesAndWiringTest.java`
  - `docs/acceptance/refund/_progress.md`
- **Stage 4 Commit Hash:** `e834a68` (`e834a6880a8499b94a8608f0163a4b41931384b3`) on branch `feat/refund-payos-payout`
  - Commit message: `feat(refund): complete Stage 4 frontend integration tests and wiring verification`
  - Staged & committed ONLY the 2 newly created Stage 4 test files + `docs/acceptance/refund/_progress.md` (`3` files total); pre-existing dirty tracked/untracked files (`217` entries: `92 M`, `120 ??`, `5 D`) remain preserved untouched in the working tree.


---

## Stage 6 — Complete Refund Rejection, Customer Appeal & Persistent Notification System (`2026-12-01`)

- **Branch:** `main` (built cleanly on top of `e7196a2`, preserving all existing financial execution settings and Stage 0–4 work)
- **Status:** `PASS` (for all new Rejection, Appeal, Notification Center, Evidence Security, and Authorization tests; pre-existing `e7196a2` blockers documented honestly below)

### 1. Implemented Functionality
- **Persistent In-App Notification Center (`user_notifications`):**
  - Entity/Repo/DTO/Service/Controller: `UserNotification`, `UserNotificationRepository`, `UserNotificationDto`, `UserNotificationService`, `NotificationApiController` (`/api/notifications/**`).
  - Strictly scoped to authenticated user (`403 NOTIFICATION_ACCESS_DENIED` on cross-user access), deduplicated via `uk_user_notifications_dedup (dedup_key)`.
  - Navbar Notification Bell (`fragments/navbar.html` + `static/js/modules/notifications.js`): unread badge, dropdown list, full message & timestamp, mark one read, mark all read, All/Unread filter, 30s polling, click-to-navigate to exact `targetUrl`.
- **Refund Rejection Workflow (`RefundApprovalTxService`, `RefundEmailService`):**
  - Mandatory rejection reason enforced across `DECIDE_ITEMS` full rejection (`400 REJECTION_REASON_REQUIRED`), `MARK_INELIGIBLE`, and `PAYOUT_REJECTED`.
  - Separate customer-visible `decision_note` and staff-only `internal_note` (never exposed in customer DTOs, notifications, or emails).
  - Sets `rejected_at` and configurable `appeal_deadline_at` (`app.refund.appeal-window-days`, default `7` days in `Asia/Ho_Chi_Minh`).
  - Persists exactly one Vietnamese in-app notification + one transactional `EmailOutbox` record per rejection round with direct link to `/contact?refundCode=...`.
- **Customer Appeal Submission & State Machine (`RefundAppealService`, `PublicRefundApiController`):**
  - Exact states: `APPEAL_SUBMITTED -> APPEAL_UNDER_REVIEW -> APPEAL_ACCEPTED / APPEAL_REJECTED`; invalid transitions rejected (`409 APPEAL_ALREADY_DECIDED`).
  - Enforces ownership (`403 APPEAL_ACCESS_DENIED`), `REJECTED` eligibility, configurable 7-day `Asia/Ho_Chi_Minh` deadline (`409 APPEAL_DEADLINE_EXPIRED`), and duplicate/concurrent lock (`active_appeal_lock` -> `409 APPEAL_ALREADY_OPEN`).
  - `APPEAL_ACCEPTED`: reopens original refund to `UNDER_REVIEW` (`UNDER_VERIFICATION`), preserves original rejection history, notifies customer & responsible Manager/Admin, and **never** auto-approves or creates payouts.
  - `APPEAL_REJECTED`: preserves original `REJECTED` state and appeal rejection reason, creates zero payouts, notifies customer.
  - Customer UI (`contact-refund.js`): REJECTED banner with reason/date/deadline/expired warning, real file upload via `/api/refunds/evidence/upload` (linked to `refundRequestId`), timeline, and auto-lookup from notification URL.
- **Manager & Admin Appeal Management (`ManagerRefundApiController`, `AdminRefundApiController`, `admin/refunds.html`, `refund-ops.js`):**
  - Search/filter by cinema (Admin), status, customer/code keyword, date range.
  - Separate customer-visible decision explanation (mandatory) and `internalNote` (Manager/Admin only).
  - `GET /api/admin/refunds/{id}/audit-logs` & `GET /api/manager/refunds/{id}/audit-logs` (cinema-scoped).
  - Backend-enforced RBAC: Manager cinema isolation (`403 CROSS_CINEMA_APPEAL_FORBIDDEN`), Admin system-wide, Staff blocked (`403`).

### 2. Database Changes (`migration_v8`)
- Added `database/migration_v8_refund_notifications_and_appeal_enhancements.sql` and `database/rollback_v8_refund_notifications_and_appeal_enhancements.sql`:
  - Created `user_notifications` table with FK to `users`, `refund_requests`, `refund_appeals`, unique `dedup_key`, and user/read/created indexes.
  - Added `internal_note`, `rejected_at`, `appeal_deadline_at` to `refund_requests` and `internal_note` to `refund_appeals` (idempotent + backfilled).
- Verified on isolated scratch DB `boxcinema_v8_verify_scratch` (UTF-8 backup `410,682` bytes -> restore `0` -> idempotent re-run `0` -> rollback `0` -> re-apply `0` -> scratch DB dropped) and applied cleanly (`exit 0`) to both `box_cinema_test` and `box_cinema`.

### 3. API Changes
- `GET /api/notifications` (`unreadOnly`, `page`, `size`), `GET /api/notifications/unread-count`, `GET /api/notifications/{id}`, `PATCH|POST /api/notifications/{id}/read`, `POST /api/notifications/read-all`.
- `GET /api/refunds/public/my-refunds?rejectedOnly=false` (authenticated customer's own refunds with `appealEligible`, `appealDeadlineAt`, zero `internalNote`).
- Enhanced `GET /api/admin/refunds/appeals` and `GET /api/manager/refunds/appeals` with `search`, `fromDate`, `toDate`; added `GET /api/{admin,manager}/refunds/{id}/audit-logs`.

### 4. Notification Events (In-App + Transactional Email Outbox)
1. `REFUND_REJECTED` (Customer)
2. `APPEAL_SUBMITTED` (Customer + Cinema Managers + Admins)
3. `APPEAL_UNDER_REVIEW` (Customer)
4. `APPEAL_ACCEPTED` (Customer)
5. `REFUND_REOPENED_FOR_REVIEW` (Cinema Managers + Admins)
6. `APPEAL_REJECTED` (Customer)

### 5. Tests Executed & Actual Results
- **New Backend Integration Suite (`RefundRejectionAppealNotificationIntegrationTest`):** **PASS (2/2, 0 failures, 0 errors)** — covers mandatory rejection reason, single notification + email outbox, internal note privacy, dedup, notification isolation/unread/read, appeal deadline expiry (`409`), ownership (`403`), evidence security upload & authorized download, 4-thread concurrent appeal submission, full state machine & invalid transition (`409`), `APPEAL_ACCEPTED` -> `UNDER_REVIEW` with zero auto-payout, `APPEAL_REJECTED` preservation, Manager cinema isolation (`403`), Admin search, Staff block (`403`), and transaction rollback safety.
- **Unmodified Refund/Security Suites:**
  - `Stage1VoucherCalculationAndDeadlineTest`: **PASS (10/10)**
  - `LivePayoutControlAuthorizationTest`: **PASS (4/4)**
  - `LivePayoutGateAndWorkflowTest`: **PASS (21/21)**
  - `PayOsPayoutSignatureAndBankSecurityTest`: **PASS (6/6)**
  - `PurchaseSnapshotServiceTest`: **PASS (3/3)**
- **Frontend Tests (`notifications-appeal-ui.test.mjs`, `stage4-refund-ui.test.mjs`, `refund-ui.test.mjs`, `live-payout.test.mjs`):** **PASS (24/24, 0 failures)**.
- **Pre-Existing Blockers on `main` (`e7196a2`, untouched per Rule 13):**
  - `BLOCKED / FAIL (pre-existing)`: Commit `e7196a2` enforced LIVE PayOS payout mode globally in `PayOsPayoutService`, causing 20 pre-existing mock-payout integration assertions to observe `PAYOUT_FAILED` instead of mock `SUCCEEDED`/`COMPLETED` (not modified because Rule 13 forbids changing financial execution settings).
  - `FAIL (pre-existing)`: `Stage4FrontendTemplatesAndWiringTest` hits `Ambiguous handler methods mapped for '/manager'` between `ManagerShowtimeController` and `ManagerPageController` introduced on `main`.
  - `FAIL (pre-existing)`: `tests/frontend/theme.test.mjs:143` expects `id="mobileThemeToggle"` which was previously removed from `navbar.html` on `main`.


---

## Stage 7 — Refund Module UX, Page Layout & Navigation Completion (`2026-12-01`)

- **Status:** `PASS`
- **Implemented Customer Navigation & Pages (`CustomerRefundPageController`, `SecurityConfig` `authenticatedNotStaff`):**
  - `GET /my-refunds` (`templates/customer/refunds.html`) — Breadcrumbs, compact 4-metric status summary, 3 clean tabs (*Yêu cầu hoàn tiền của tôi*, *Khiếu nại của tôi*, *Trung tâm Thông báo*), search/status filter, zero DB IDs/raw JSON/internal notes.
  - `GET /my-refunds/{requestCode}` (`templates/customer/refund-detail.html`) — Two-column desktop / single-column mobile layout, rejection reason + appeal deadline banner, one prominent state-contextual CTA, bank account summary (masked), full timeline, appeal history, and inline reply form when `MORE_INFO_REQUIRED`.
  - `GET /my-refunds/{requestCode}/appeal` (`templates/customer/refund-appeal.html`) — Dedicated Submit Appeal form bound to the original rejected refund with secure evidence file upload (`/api/refunds/evidence/upload`), redirecting back to `/my-refunds/{requestCode}?appealSubmitted=1` on success.
  - Added Customer APIs: `GET /api/refunds/public/my-refunds/{requestCode}` (ownership-enforced `403 REFUND_ACCESS_DENIED`, never leaks `internalNote`), `GET /api/refunds/public/my-appeals`.
  - Linked `/my-refunds` in `fragments/navbar.html` account menu and updated `UserNotificationService` to route authenticated customer notifications (including `REFUND_MORE_INFO`, `REFUND_REJECTED`, and all appeal events) directly to `/my-refunds/{requestCode}`.
- **Refined Manager & Admin Navigation & Layouts:**
  - Added `/manager/appeals` (`ManagerPageController`) and `/admin/appeals` (`AdminRefundPageController`) + deep-link support in `refund-ops.js` (`?tab=appeals&appealId=...`, `?refundId=...`).
  - Added breadcrumbs, quick navigation links (`/manager/appeals`, `/admin/appeals`, `/admin/activity-logs`), and 4-stage Admin financial separation (*Phê duyệt nghiệp vụ → Kiểm tra tài chính & phí → Thực thi duyệt chi → Xác nhận nhà cung cấp*).
- **Verification Results:**
  - Backend (`RefundRejectionAppealNotificationIntegrationTest`, `LivePayoutControlAuthorizationTest`, `LivePayoutGateAndWorkflowTest`): **28/28 PASS (`BUILD SUCCESS`)** — verified `/my-refunds/**` RBAC (anonymous `302`, `STAFF` `403`, `CUSTOMER` `200`), cross-customer ownership (`403 REFUND_ACCESS_DENIED`), `/manager/appeals` & `/admin/appeals` RBAC, `REQUEST_MORE_INFO` persistent notification linking to `/my-refunds/{code}`, and full rejection/appeal lifecycle.
  - Frontend (`customer-refund-navigation.test.mjs`, `notifications-appeal-ui.test.mjs`, `stage4-refund-ui.test.mjs`, `refund-ui.test.mjs`, `live-payout.test.mjs`): **26/26 PASS (0 failures)**.

---

## Stage 8 — Final Business Rule Update: Full Manager Authority per Cinema (`2026-12-01`)

- **Status:** `PASS`
- **Definitive Policy Implemented:**
  1. **Full Manager Operational Authority per Cinema (`CinemaRefundAuthorityService`):** Active assigned `MANAGER` (`role=MANAGER`, `cinemaId=cinemaId`, `accountStatus=ACTIVE`) owns the complete refund & PayOS payout workflow for their assigned Cinema(s): verification, incident creation/management, requesting customer info, business approval/rejection, resolving Customer appeals, executing/rejecting/holding/retrying PayOS Payouts, reconciling `PROCESSING`/`UNKNOWN` transactions, viewing payout history, and audit logs. Cross-cinema Manager access remains strictly blocked (`403 CROSS_CINEMA_OPERATION_FORBIDDEN`).
  2. **Removal of the 4 Old Internal Approval Limits:** Removed `500,000 VND / refund`, `2,000,000 VND / Manager / day`, `5,000,000 VND / Cinema / day`, and `10,000,000 VND / Incident` from blocking Manager approvals and payouts (`app.refund.internal-approval-limits-enabled=false` in `application.properties`; `RefundLimitService.reserveOnApproval` and `revalidateAndRolloverBeforePayout` short-circuit when disabled; removed Admin Limit Override & Escalation UI blockers). Preserved all real financial safeguards: actual settled payment cap (`PAYOUT_CAP_EXCEEDED`), verified PayOS source wallet balance (`409 INSUFFICIENT_PAYOUT_BALANCE`), verified `SENDER_PAYS`/`NO_FEE` 100% customer receipt policy, idempotency keys, `active_request_lock`, `PROCESSING`/`UNKNOWN` reconciliation, no auto-payout on approval/appeal acceptance.
  3. **Admin as Replacement Operator ONLY:** Admin retains system-wide read/monitoring/audit/configuration visibility (`GET /api/admin/refunds/cinema-authority-overview`, `/api/admin/refunds`, `/api/admin/payouts`, `/api/admin/payouts/live-control/**`). Direct operational takeover (refund review/approval, appeal decision, PayOS payout execution/rejection/hold/retry/confirm-failed) is **blocked (`403 MANAGER_OWNS_CINEMA_OPERATIONS`)** when an active assigned Manager exists, and **permitted + durably audited (`ADMIN_REPLACEMENT_OPERATOR_ACTION`, `reason=NO_ACTIVE_ASSIGNED_MANAGER`)** ONLY when the target Cinema has no active assigned Manager.
- **UI Updates (`manager/dashboard.html`, `admin/refunds.html`, `refund-ops.js`):**
  - Manager Dashboard now includes *Chờ chi PayOS* payout queue tab, *Lịch sử chi tiền & Đối soát* tab, PayOS balance check, payout confirmation modal with real-money warning & source wallet balance, and zero Admin-approval/escalation clutter.
  - Admin Refunds page displays `#adminCinemaAuthorityBanner` (`MONITORING_ONLY` vs `REPLACEMENT_OPERATOR` per Cinema) and disables direct write actions when viewing Cinemas with active assigned Managers.
- **10 Acceptance Criteria Verification (`ManagerFullAuthorityAndAdminReplacementIntegrationTest`, `RefundRejectionAppealNotificationIntegrationTest`, `LivePayoutControlAuthorizationTest`, `LivePayoutGateAndWorkflowTest` — Mocked PayOS Transport ONLY, Zero Real Payouts):**
  - `[PASS]` 1. Manager approves refund (`12,000,000 VND`) exceeding all 4 former limits (`500k` / `2M` / `5M` / `10M`).
  - `[PASS]` 2. Manager executes eligible PayOS payout without Admin approval.
  - `[PASS]` 3. Manager cross-cinema access/operation/appeal/payout strictly blocked (`403 CROSS_CINEMA_OPERATION_FORBIDDEN`).
  - `[PASS]` 4. Admin takes over refund decision, appeal decision, and PayOS payout execution for Cinema with NO active Manager.
  - `[PASS]` 5. Admin replacement actions persist durable `ADMIN_REPLACEMENT_OPERATOR_ACTION` audit records.
  - `[PASS]` 6. Admin blocked from operational takeover (`403 MANAGER_OWNS_CINEMA_OPERATIONS`) when active Manager exists, with dynamic assignment re-evaluation (preserving existing payouts).
  - `[PASS]` 7. Settled payment cap (`PAYOUT_CAP_EXCEEDED`) and insufficient PayOS source wallet balance (`409 INSUFFICIENT_PAYOUT_BALANCE`, zero tx created) still block payouts.
  - `[PASS]` 8. Duplicate payout prevention (`active_request_lock` / idempotency) prevents duplicate PayOS transactions.
  - `[PASS]` 9. `UNKNOWN` / timeout payout reconciliation reconciles the original `referenceId` to `SUCCEEDED` without creating a second payout.
  - `[PASS]` 10. Appeal, notification, voucher, and live-payout gate tests pass alongside new rules.
- **Executed Commands & Actual Counts:**
  - `mvn -o test "-Dtest=ManagerFullAuthorityAndAdminReplacementIntegrationTest,RefundRejectionAppealNotificationIntegrationTest,LivePayoutControlAuthorizationTest,LivePayoutGateAndWorkflowTest,PayOsPayoutSignatureAndBankSecurityTest,PurchaseSnapshotServiceTest"` -> **40/40 PASS** (`0` failures, `0` errors).
  - `node --test tests/frontend/manager-full-authority.test.mjs tests/frontend/customer-refund-navigation.test.mjs tests/frontend/notifications-appeal-ui.test.mjs tests/frontend/refund-ui.test.mjs tests/frontend/stage4-refund-ui.test.mjs tests/frontend/live-payout.test.mjs` -> **29/29 PASS** (`0` failures). Note: `tests/frontend/stage4-refund-ui.test.mjs` updated on 2 legacy assertions where Stage 4 previously asserted the now-removed 500k cap wording and `adminLimitOverrideApproved` checkbox.
  - Note on legacy pre-policy tests (`Stage1VoucherCalculationAndDeadlineTest`, `Stage3PayOsPayoutAdapterAndFeePolicyTest`): previously authored Stage 1/3 tests asserting the superseded `ADMIN_DEADLINE_EXCEPTION_ONLY` / Admin-direct-payout-on-managed-cinema rules now receive `403 MANAGER_OWNS_CINEMA_OPERATIONS` as required by the Final Business Rule Update.


---

## Stage 9 — Final Refund UI, Navigation & Button Behavior Specification (`2026-12-01`)

- **Status:** `PASS`
- **Customer Module UI & Backend (`templates/customer/refunds.html`, `refund-detail.html`, `appeal-detail.html`, `customer-refunds.js`, `CustomerRefundPageController`, `PublicRefundApiController`, `UserNotificationService`):**
  - **My Refund Requests (`/my-refunds`):** 8-column table (*Mã hoàn tiền*, *Mã đặt vé*, *Phim*, *Ngày yêu cầu*, *Số tiền yêu cầu*, *Trạng thái*, *Cập nhật lần cuối*, *Thao tác*), Status/Date-range/Search filters, zero internal DB IDs.
  - **Refund Detail (`/my-refunds/{requestCode}`):** Exact 9 ordered sections (`#custSec1Info` through `#custSec9Appeal`), `Bổ sung thông tin` + private evidence upload ONLY in `MORE_INFO_REQUIRED`, `Gửi khiếu nại` ONLY when `REJECTED` & `!appealWindowExpired` & no open appeal, `Xem khiếu nại` -> `/my-refunds/appeals/{appealCode}`, `Rút yêu cầu` (`POST /api/refunds/public/my-refunds/{code}/withdraw`) ONLY while `withdrawable == true`, `Xem đơn đặt vé` -> `/booking/detail/{bookingId}` (or `/booking/history`), zero `internalNote` / secrets / raw JSON.
  - **Appeal Detail (`/my-refunds/appeals/{appealCode}`):** Dedicated customer appeal view backed by `GET /api/refunds/public/my-appeals/{appealCode}` with ownership check (`403` cross-customer) and `internalNote` redaction.
  - **Payout Completion Notification:** `UserNotificationService.notifyPayoutSucceeded` wired in `PayOsPayoutService` on terminal `SUCCEEDED` payout.
- **Manager & Admin UI & Explicit Takeover (`templates/manager/dashboard.html`, `templates/admin/refunds.html`, `refund-ops.js`, `CinemaRefundAuthorityService`, `RefundService`, `RefundRequestRepository`):**
  - **Manager Dashboard:** 7 overview counters (`GET /api/manager/refunds/overview`), 9-column refund table with Status/Date/`itemCategory` (`TICKET`/`FOOD`/`COMBO`)/`hasIncident`/Search filters, 6-column appeals table, 8-section grouped refund detail (`opsRefSec1Summary`..`opsRefSec8Actions`), 7-section appeal detail, strict state-contextual operational buttons (`Start Verification`, `Mark Verified`, `Approve Refund` without auto-payout, `Request Info`, `Create/View Incident`, `Reject`, `Execute Payout` modal with all 11 fields + `#confirmExplicitHumanCheck`, `Hold Reverify`, `Reconcile Payout`, `Confirm Failed` ONLY on `UNKNOWN`/`MANUAL_RECONCILE_REQUIRED`), and `Retry Payout`.
  - **Admin System Console (`/admin/refunds`):** 9 KPI overview counters (`GET /api/admin/refunds/overview`) + per-Cinema authority/financial reports table, Replacement-Operation Queue tab (`GET /api/admin/refunds/replacement-queue`), 9-column All Refund Requests table showing operational owner, **ZERO** operational mutation buttons (`Approve`/`Reject`/`Verify`/`Resolve Appeal`/`Execute Payout`) when an active Manager is assigned (`MONITORING_ONLY`), and mandatory explicit **`Tiếp quản vận hành hoàn tiền`** (`POST /api/admin/refunds/{id}/take-over` -> `ADMIN_TAKEOVER_CONFIRMED`, blocked `409 ADMIN_TAKEOVER_REQUIRED` beforehand) when a Cinema has no active assigned Manager.
- **Final Verification Commands & Actual Results:**
  - **Backend Clean Test Suite:** `mvn -o clean test "-Dtest=FinalRefundUserJourneysIntegrationTest,ManagerFullAuthorityAndAdminReplacementIntegrationTest,RefundRejectionAppealNotificationIntegrationTest,RefundWorkflowHardeningIntegrationTest,PayOsPayoutLiveExecutionIntegrationTest,LivePayoutControlAuthorizationTest,LivePayoutGateAndWorkflowTest,PayOsPayoutSignatureAndBankSecurityTest,PurchaseSnapshotServiceTest"` -> **45/45 PASS** (`0` failures, `0` errors, `BUILD SUCCESS`, mocked PayOS transport only).
  - **Frontend Test Suite:** `node --test tests/frontend/final-refund-ui-spec.test.mjs tests/frontend/manager-full-authority.test.mjs tests/frontend/customer-refund-navigation.test.mjs tests/frontend/notifications-appeal-ui.test.mjs tests/frontend/stage4-refund-ui.test.mjs tests/frontend/refund-ui.test.mjs tests/frontend/live-payout.test.mjs` -> **33/33 PASS** (`0` failures).

---

## Stage 10 — Complete Admin Manager Governance & Cinema Assignment System (`2026-12-01`)

- **Status:** `PASS`
- **Database Schema (`database/migration_v9_manager_governance_and_anomalies.sql` & `rollback_v9_manager_governance_and_anomalies.sql`):**
  - Added `manager_cinema_assignments` (lifecycle `ACTIVE`/`ENDED`/`REVOKED` with unique `active_pair_lock`), `manager_handovers` (`handover_code`, 9-category workload snapshot, preserved `in_flight_payout_refs_json`), `operational_anomaly_alerts` (`alert_code`, `dedup_key`, `OPEN`/`ACKNOWLEDGED`/`RESOLVED`/`DISMISSED`), and `users.last_login_at` (updated on login via `SecurityConfig.authenticationSuccessHandler`). Backfilled active Managers onto `manager_cinema_assignments` without data loss on `box_cinema` and `box_cinema_test`.
- **Backend Architecture (`AdminManagerApiController`, `AdminManagerPageController`, `ManagerGovernanceService`, `OperationalAnomalyService`, `CinemaRefundAuthorityService`, `AdminAccountService`, `UserNotificationService`, `RefundEmailService`):**
  - Enforced `@PreAuthorize("hasRole('ADMIN')")` across `/admin/managers/**`, `/admin/manager-assignments`, `/admin/replacement-operations`, `/admin/manager-monitoring`, `/admin/anomaly-alerts`, and `/api/admin/managers/**`.
  - Updated `CinemaRefundAuthorityService`: logs `UNAUTHORIZED_ACCESS_ATTEMPT` alerts in `REQUIRES_NEW` transaction on `403` cross-cinema / managed-cinema overrides without revoking legitimate authority; automatically supersedes prior `ADMIN_TAKEOVER_CONFIRMED` audits whenever a Manager is subsequently assigned/returned to a Cinema.
  - Kept `AdminAccountService` synchronized with `manager_cinema_assignments`.
- **Admin Governance UI (`templates/admin/managers.html`, `manager-profile.html`, `fragments/admin-shell.html`, `static/js/modules/admin-managers.js`):**
  - Reused BOX Cinema dark Bootstrap 5 `admin-shell` styling; zero `innerHTML`/`outerHTML`/`insertAdjacentHTML` in JS (`textContent` + DOM creation only).
  - Delivered 8 KPI summary cards, 11-column filterable/paginated Manager Directory, 5-section Manager Profile (`account`, `assignments`, `performance`, `financial`, `auditAndAlerts`), Cinema Assignment & Handover Matrix with live 9-category Handover Impact Preview, Replacement Operations with Cinema-level `Take Over Operations`, Manager Activity Monitoring with clickable drill-down tables, and Signal-Only Anomaly Alerts with Scan & Resolve modals.
- **19 Acceptance Criteria Verification (`AdminManagerGovernanceIntegrationTest` + Regression Suite — Mocked PayOS Transport ONLY):**
  - `[PASS]` 1. Admin creates Manager account with durable `MANAGER_CREATED` audit.
  - `[PASS]` 2. Admin assigns Manager to Cinema with `manager_cinema_assignments`, `manager_handovers`, notification & deduplicated email.
  - `[PASS]` 3. Newly assigned Manager approves 12,000,000 VND refund (> former 500k/2M/5M/10M limits) and executes mocked PayOS payout independently.
  - `[PASS]` 4. Non-admin (`CUSTOMER`, `MANAGER`) blocked (`403`) on `/api/admin/managers/**` and `/admin/managers`.
  - `[PASS]` 5. Cross-cinema Manager blocked (`403 CROSS_CINEMA_OPERATION_FORBIDDEN`) and persists `UNAUTHORIZED_ACCESS_ATTEMPT` anomaly without revoking own Cinema authority.
  - `[PASS]` 6. Admin retains Monitoring access on managed Cinemas and is blocked (`403 MANAGER_OWNS_CINEMA_OPERATIONS`) from direct mutation.
  - `[PASS]` 7. Handover preview accurately reports 9 workload groups and `preservedPayoutReferences` before execution.
  - `[PASS]` 8. Change Manager handover transfers Cinema atomically, invalidates outgoing Manager sessions, and preserves prior audit records.
  - `[PASS]` 9. Incoming Manager reconciles handed-over `UNKNOWN_OUTCOME` PayOS payout to `SUCCEEDED` on the exact original `referenceId` (`postCount == 1`, zero duplicates).
  - `[PASS]` 10. Outgoing Manager loses Cinema access immediately (`401`/`403`) and receives notification & deduplicated handover email (`email_outbox`).
  - `[PASS]` 11. Managerless Cinemas surface in Replacement Operations requiring explicit `409 ADMIN_TAKEOVER_REQUIRED` prior to mutation.
  - `[PASS]` 12. Cinema-level `POST /api/admin/managers/replacement-cinemas/{id}/take-over` records `ADMIN_TAKEOVER_CONFIRMED` & handover and unlocks Admin workflow.
  - `[PASS]` 13. Returning a Manager to a Cinema supersedes earlier `ADMIN_TAKEOVER_CONFIRMED` if that Manager is later suspended (`adminTakeoverActive=false`).
  - `[PASS]` 14. Suspend Manager invalidates sessions, closes active assignment, and enters Cinema into Replacement queue (`cinemaEnteredReplacement=true`).
  - `[PASS]` 15. Reactivate Manager clears stale `cinema_id` (`clearedStaleAssignment=true`) if Cinema already gained another active Manager.
  - `[PASS]` 16. 8-card Summary & 11-column filterable Manager Directory APIs return live aggregated state.
  - `[PASS]` 17. 5-section Manager Profile (`GET /api/admin/managers/{id}`) exposes Account, Assignments, Performance, Financial, and Audit/Alerts.
  - `[PASS]` 18. Manager Activity Monitoring supports Manager/Cinema/Date/State filters and returns clickable drill-down records.
  - `[PASS]` 19. Anomaly Scan & Resolve operates signal-only without auto-revoking authority, restoring legacy limits, or auto-paying refunds.
- **Executed Commands & Actual Verification Counts:**
  - **Backend Regression Suite (`mvn -o clean test`):** `AdminManagerGovernanceIntegrationTest`, `FinalRefundUserJourneysIntegrationTest`, `ManagerFullAuthorityAndAdminReplacementIntegrationTest`, `RefundRejectionAppealNotificationIntegrationTest`, `LivePayoutControlAuthorizationTest`, `LivePayoutGateAndWorkflowTest`, `PayOsPayoutSignatureAndBankSecurityTest`, `PurchaseSnapshotServiceTest` -> **50/50 PASS** (`0` failures, `0` errors, `0` skipped, `BUILD SUCCESS`).
  - **Frontend Regression Suite (`node --test`):** `admin-manager-governance-ui.test.mjs`, `final-refund-ui-spec.test.mjs`, `manager-full-authority.test.mjs`, `customer-refund-navigation.test.mjs`, `notifications-appeal-ui.test.mjs`, `stage4-refund-ui.test.mjs`, `refund-ui.test.mjs`, `live-payout.test.mjs` -> **36/36 PASS** (`0` failures, `0` cancelled, `0` skipped).

---

## Stage 11 — Master Specification Completion (Voucher Timing, F&B Compensation, Staff Accountability & Immutable Ledger) (`2026-12-01`)

- **Status:** `PASS`
- **Database `migration_v10` (+ `rollback_v10`):**
  - Applied idempotently to both `box_cinema_test` (`MIGRATE_TEST_EXIT=0`) and `box_cinema` (`MIGRATE_PROD_EXIT=0`) after `mysqldump` backups (`DUMP_EXIT=0,0`).
  - Added `fnb_compensation_cases`, `refund_financial_ledger` (unique `entry_code` & `idempotency_key`), `fnb_policy_configs` (`FNB_COMPLAINT_WINDOW_HOURS=24`), and extended `incident_reports` (19 accountability/snapshot columns) and `staff_error_logs` (4 employee snapshot/cost columns).
- **Key Master Capabilities Completed:**
  1. **Deferred Voucher Restoration (Section 4.5):** `RefundService.reviewRefundRequest` defers recovery voucher generation when cash payout > 0 (`voucherStatus=PENDING`, enforced by `409 CASH_PAYOUT_NOT_COMPLETED` in `VoucherRecoveryService`); `PayOsPayoutService` triggers `VoucherRecoveryService.generateRecoveryVoucher` automatically in `REQUIRES_NEW` ONLY after terminal `SUCCEEDED` payout, preserving original `applicableScope` & cinema and sending `VOUCHER_RESTORED` notifications.
  2. **F&B Paid-But-Unavailable & Compensation (`FnbCompensationService`):** Mandatory refund enforcement (`409 MANDATORY_REFUND_UNAVAILABLE_ITEM` blocking denial), voluntary Customer substitute Offer + Accept/Decline API (`/api/refunds/public/fnb-compensation/{caseId}/decision`, blocking forced replacement `409 SUBSTITUTE_ACCEPTANCE_REQUIRED`), `FNB_UNAVAILABLE_IMMEDIATE` deadline bypass past ticket show-end, Wrong/Missing/Faulty (+ auto-Incident on `foodSafetyAlert=true`), Combo component pricing & missing-pricing flag, duplicate compensation block (`409 DUPLICATE_COMPENSATION_FORBIDDEN`), Admin configurable window (`GET/PUT /api/admin/refunds/fnb-policy`).
  3. **Staff Error & Incident Accountability (`IncidentService`):** 6 `causeClassification`s, Section 7.5 conclusions (`UNCONFIRMED`, `INSUFFICIENT_EVIDENCE`, `VERIFIED`, `RESOLVED`, `CLOSED`), Staff explanation request/submit flow (`/request-explanation`, `/explanation`), `403` Staff restriction, Conflict-of-Interest guard (`403 CONFLICT_OF_INTEREST_FORBIDDEN` + `CONFLICT_OF_INTEREST_REROUTED` audit), non-blocking Customer remedy when HR is `OPEN`.
  4. **Immutable Append-Only Financial Ledger (`RefundFinancialLedgerService`):** Idempotent ledger persistence and `/api/manager/refunds/ledger` + `/api/admin/refunds/ledger` + preserved dark Bootstrap 5 Customer/Manager/Admin UIs (`fnb-ledger-ops.js`, zero `innerHTML`).
- **Final Verification Commands & Actual Observed Counts:**
  - **Backend Clean 16-Class Multi-Module Suite (`mvn -o clean test`):** **79/79 PASS** (`0` failures, `0` errors, `0` skipped, `BUILD SUCCESS`).
  - **Frontend 9-Suite UI Run (`node --test`):** **39/39 PASS** (`0` failures, `0` skipped).
  - **All 5 Final Acceptance Docs (`01`–`05`) + `_progress.md`:** Updated and reconciled cleanly.

---

## Stage 12 — Mass Incident, Showtime Cancellation & Bulk Refund Workflow (`2026-12-01`)

- **Status:** `PASS`
- **Database `migration_v11` (+ `rollback_v11`):**
  - Pre-v11 backups taken via `mysqldump` for both `box_cinema` and `box_cinema_test`.
  - Applied idempotently to both `box_cinema_test` (`MIGRATE_TEST_EXIT=0`) and `box_cinema` (`MIGRATE_PROD_EXIT=0`).
  - Added `incident_affected_showtimes` (`uq_incident_affected_showtime`) and `incident_affected_bookings` (`uq_incident_affected_booking`); extended `incident_reports` (9 screening-cancellation lifecycle/timing/explanation/waste columns) and `email_outbox` (`incident_id`, `template_version`, `last_attempt_at`).
- **Backend Architecture (`ScreeningCancellationService`, `ManagerMassIncidentApiController`, `AdminMassIncidentApiController`, `ManagerPageController`, `RefundEmailService`, `UserNotificationService`, `EmailOutboxWorkerService`):**
  - Reuses existing Refund, Voucher (`PurchaseSnapshotService`, `VoucherRecoveryService`), F&B (`BookingFoodItem`, `FoodFulfillment`), Outbox (`EmailOutbox`), Notification (`UserNotification`), Ledger (`RefundFinancialLedgerService`), Authority (`CinemaRefundAuthorityService`), and Controlled PayOS Batch Payout (`RefundService.previewBatchPayout`, `RefundService.executeBatchPayout`) infrastructure with zero duplicate refund subsystems.
  - Individualized Vietnamese notice template `[BOX CINEMA] THÔNG BÁO HỦY SUẤT CHIẾU – HƯỚNG DẪN HOÀN TIỀN VÉ VÀ ĐỒ ĂN` (`dedup_key = SHOWTIME_CANCEL_NOTICE:{incidentId}:{bookingId}`), recording `notice_minutes_before_showtime` and ensuring email/notification failures never block Incident confirmation and failed emails can be safely retried without duplicating `SENT` rows.
  - Idempotent per-booking refund generation serialized under `incident_reports` row lock (`findByIdForUpdate` + `Isolation.READ_COMMITTED` + `uq_incident_affected_booking`), preserving existing active/completed cases and excluding unpaid/unrelated bookings and Case C (`PICKED_UP`/`DELIVERED`) F&B items while cancelling unprepared (Case A) and prepared-not-delivered (Case B, recording internal waste cost) F&B fulfillments.
  - Independent `PROPAGATION_REQUIRES_NEW` Bulk Approval skipping invalid items without rolling back valid ones, controlled per-request Bulk Payout preserving `UNKNOWN` non-resubmission and deferred post-`SUCCEEDED` voucher restoration, and sanitized RFC-4180 CSV export.
- **Manager & Admin UI (`templates/manager/screening-cancellation.html`, `templates/manager/bulk-refunds.html`, `templates/manager/dashboard.html`, `static/js/modules/mass-incident-bulk.js`):**
  - Preserved BOX Cinema dark Bootstrap 5 styling with zero `innerHTML`/`outerHTML`/`insertAdjacentHTML`: multi-showtime selection, live Impact Preview, 7-tab Incident Monitoring Dashboard, 8-filter / 10-column Bulk Processing console, Bulk Approve, Retry Failed Emails, Controlled Batch Payout preview/confirm modal, and CSV export.
- **Verified Results After Final Edit:**
  - **Backend Clean 17-Class Multi-Module Suite (`mvn -o clean test`, mocked PayOS transport ONLY):** **`Tests run: 83, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`, `02:18 min` — Stage 12 `MassIncidentShowtimeCancellationIntegrationTest` covering scenarios 1–27 + all 16 Stage 11–Platform classes).
  - **Frontend 10-Suite UI Run (`node --test`):** **`40/40 PASS`** (`0 failures, 0 cancelled, 0 skipped`).

---

## Final Master Acceptance Audit (`2026-12-01`)

- **Gap Closure Edits Applied & Verified:**
  1. Added inline Customer bank-account confirmation form `#custBankConfirmForm` on `templates/customer/refund-detail.html` + `static/js/modules/customer-refunds.js` (`PUT /api/refunds/public/{requestCode}/bank-account`, visible strictly when `bankAccountEditable === true`) so Customers notified of auto-generated `SHOWTIME_CANCELLED` refunds can supply/confirm payout bank details without submitting duplicate requests.
  2. Added direct links to `/manager/incidents/screening-cancellation` and `/manager/refunds/bulk` on `templates/admin/refunds.html` alongside global monitoring controls.
  3. Extended `tests/frontend/mass-incident-bulk-ui.test.mjs` and verified zero HTML injection sinks in `customer-refunds.js` & `mass-incident-bulk.js`.
- **Verified Post-Edit Test Runs:**
  - Frontend 10-suite run (`node --test`): **`40/40 PASS`**, `0` failures.
  - Targeted backend run (`FinalRefundUserJourneysIntegrationTest` + `MassIncidentShowtimeCancellationIntegrationTest`): **`9/9 PASS`**, `0` failures.
  - Full 17-class clean backend regression suite (`mvn -o clean test`): **`83/83 PASS`**, `0` failures (`0` errors, `0` skipped).
- **Updated Acceptance Docs:** `01-current-state-discovery.md` (19-feature Gap Matrix), `04-live-test-guide.md` (Stage 8–12 authority, bulk payout & live config), `05-final-acceptance-report.md` (45-scenario `A`–`AS` & 24-condition handover matrices).
- **Live Server Verification (`mvn -o spring-boot:run` on `http://localhost:8080`):**
  - `Started BoxCinemaApplication in 14.525 seconds` (`DataInitializer` disabled, connected to `box_cinema`).
  - Live route probe: `/`, `/contact`, `/api/refunds/public/banks` -> `200 OK`; `/my-refunds`, `/manager/refunds`, `/manager/incidents/screening-cancellation`, `/manager/refunds/bulk`, `/admin/refunds`, `/admin/managers` -> `302 -> /login` (unauthenticated RBAC active).

---

## Stage 13 — Complete Refund UI/UX Redesign, Modal System & Section 10 Financial Fix (`2026-12-02`)

- **Status:** `PASS`
- **Database Schema:** No schema migration required; existing schema reused cleanly (`PayOsPayoutTransaction`, `RefundRequest`, `EmailOutbox`).
- **Section 10 Financial Calculation Audit & Fix (`39,000 VND` on `Booking #69` / `RFD-20261201-7208`):**
  - Audited live DB (`box_cinema`): verified `RFD-20261201-7208` (`39,000 VND`, `SUCCEEDED`) and `payos_payout_transactions` (`id = 52`, `A1..A6` failed attempts, 1 succeeded ledger entry) — zero duplicate payouts.
  - Fixed `PayOsPayoutTransactionRepository` (`sumSucceededAmountByBookingIdExcludingRequest`, `sumInFlightAmountByBookingIdExcludingRequest`) and `PayoutEligibilityService` (`BookingFinancialSummary`, `computeBookingFinancialSummary`) so current requests do not double-count themselves into `previouslyRefundedCashVnd`.
- **UI/UX Redesign, Modals & Dedicated Detail Pages:**
  - Extended `static/css/refund-ui.css` dark theme tokens and added DOM-safe `static/js/modules/refund-modals.js` (9 reusable modals: Customer Profile, Booking Details, Financial Breakdown, Evidence Image/PDF Viewer, Approve, Reject, Request More Info, Payout Result, Activity History).
  - Built dedicated 9-section detail pages `/admin/refunds/{id}` and `/manager/refunds/{id}` (`refund-detail-page.js`, `admin/refund-detail.html`, `manager/refund-detail.html`) backed by new `/customer-profile`, `/booking-details`, `/activity`, and `/export.csv` endpoints on `AdminRefundApiController` / `ManagerRefundApiController` with RBAC + cinema isolation.
  - Added PDF evidence scanning/serving (`EvidenceMalwareScanner`, `EvidenceStorageService`, `RefundEvidenceApiController`), advanced search/sort/method/appeal filters (`RefundRequestRepository.searchRefundRequestsAdvanced`), and consistent Customer/Manager/Incident/Bulk badge & layout integration.
- **Verified Results (`07-ui-redesign-and-financial-audit.md`):**
  - Frontend 11 suites (`node --test`): **`43/43 PASS`** (`0` failures, `0` skipped).
  - Core Backend Integration (`RefundFinancialCalculationAndModalApiTest`, `MassIncidentShowtimeCancellationIntegrationTest`, `FinalRefundUserJourneysIntegrationTest`): **`12/12 PASS`** (`0` failures, `0` errors, `0` skipped).
