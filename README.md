# SmartSpend AI — Budget Management System

A full-stack personal budget manager using **Core Java 17, OOP, JDBC, MySQL-compatible SQL and React**. No Spring Boot or Maven.

## Features
- Register, sign in and sign out; accounts have separate financial records.
- Create, view, update, delete, search and filter income and expense transactions.
- Dashboard totals, category and monthly charts, monthly limits, budget alerts.
- Rule-based spending advisor and historical average estimate.
- CSV export and browser print / Save as PDF.
- Personal profile and SmartSpend favicon.

## Run locally (Windows)
1. Extract the whole project and open SmartSpend-AI in VS Code.
2. Check `java -version` (Java 17 or newer).
3. Run ` .\START.cmd ` in PowerShell, or double-click START.cmd. Keep it open.
4. Navigate to http://localhost:8085/. Create an account using a new password of at least 12 characters. Sign in, then add example records.
5. Stop with Ctrl+C. Registered accounts and records remain in the local database.
No Node or Maven is needed to run the included compiled site and Java jar.

### Database
The default local database is persistent H2 at Backend/data/smartspend.mv.db.
To use MySQL, create the smartspend schema and dedicated database user, and copy
Backend/database.properties.example to Backend/database.properties. Fill in the
correct local credentials. Never commit that file. Restart START.cmd.

The account update creates **ss_users, ss_transactions, ss_sessions**. Older
single-user `transactions` and `profile` tables are not deleted or modified.
New accounts start empty; older records are not automatically imported into
an account. Back up the original database before changing database configuration.
Online and local databases are separate; local accounts do not automatically become cloud accounts.

### Check your database
After registering and adding a sample record in the local website, execute:
```sql
USE smartspend;
SHOW TABLES;
SELECT id, name, email, monthly_budget FROM ss_users;
SELECT id, user_id, type, amount, category FROM ss_transactions;
```
Do not publish real records, password hashes, or session data.

## Architecture
React sends JSON to the JDK HTTP server. AuthService validates passwords using
PBKDF2-HMAC-SHA256 with random salts and 600,000 iterations. Authenticated sessions
use random tokens; only their SHA-256 hashes and expirations are stored. The session
cookie is HttpOnly, SameSite=Lax, and Secure when hosted. Writes require a custom
same-origin request header; the server does not enable CORS. A per-account/global
process-local rate limit helps limit login and registration attempts.
The server gets the account ID from the session, never from a user-supplied ID.
TransactionRepository applies account ID to every SELECT, UPDATE, DELETE and INSERT.
FinanceService calculates balances using BigDecimal and transparent Java rules.
BudgetServer hosts the UI and API on one origin.

## Edit the project
Backend/src/com/smartspend: Database.java, AuthService.java, TransactionRepository.java,
BudgetServer.java, FinanceService.java, Profile.java, Transaction.java.
After editing Java, use a JDK and run Backend/build.cmd and START.cmd.
Frontend: run `npm ci`, then `npm run dev` (Vite on port 5173 with same-origin API proxy).
For the Java-hosted UI, `npm run build` recreates Frontend/dist.
A frontend build and Java jar are included in the downloadable update.
The Dockerfile builds both from source on Render.

## Deploy online
See [DEPLOY.md](DEPLOY.md). Cloud mode requires a separately hosted MySQL-compatible
database over verified TLS; it cannot fall back to local or temporary H2 storage.
Keep DB_URL, DB_USER and DB_PASSWORD in Render Environment, never in GitHub.

## API overview
Public: GET /api/test; POST /api/auth/register; POST /api/auth/login.
POST /api/auth/logout; GET /api/auth/me; GET /api/all; POST /api/add;
GET/PUT/DELETE /api/transactions/{id}; GET /api/balance; GET /api/summary;
GET/PUT /api/profile; GET /api/insights; POST /api/advisor.
Private data endpoints require a valid session cookie. POST, PUT and DELETE require
X-SmartSpend-Request: 1. JSON bodies use Content-Type: application/json.
Unauthenticated requests return 401. Other users' record IDs return 404.

## Testing and limitations
Backend/test/account_test.py exercises real HTTP registration, login, logout,
account isolation, CRUD, rejected cross-site/missing-header requests and SPA routes.
Use a separate test database, never the real database. Frontend npm test checks
account gating and profile initials.
This is a student portfolio app, not a production financial service. Email ownership
verification, password recovery, multi-factor auth, account deletion, monitoring,
distributed rate limiting and an independent security audit are not included.
Use fictional financial records, never bank credentials or confidential financial
information. The rule-based advisor is not a machine learning or investment model.
