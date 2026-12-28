# SmartSpend AI — Budget Management System
A local full-stack personal budget tracker based on the existing Lovable React project
from https://github.com/smadhu1230/spendcraft-ai (main, commit 8440833).
The backend is **plain Java 17, JDBC and SQL. No Spring Boot, no Maven.**

## Run on Windows (recommended)
1. Extract the entire ZIP into a folder. Keep Frontend and Backend side by side.
2. Open the extracted SmartSpend-AI folder in VS Code.
3. Check `java -version` in PowerShell. Java 17 or newer must be installed.
4. Double-click START.cmd (or run ` .\START.cmd ` from SmartSpend-AI).
5. Wait for "Website: http://localhost:8085/" in the window. Leave it open.
6. Open **http://127.0.0.1:8085/** in the browser. The prebuilt React website is served by Java.
7. To stop, press Ctrl+C in the server window.

No npm install, Node, Maven, Spring Boot, or MySQL installation is necessary for the quick start.
The default database is a persistent H2 SQL file at Backend/data/smartspend.mv.db.
It is empty on first run. Stopping the server does NOT delete your transactions.

If 8085 is occupied, stop the other project first or use a different port:
```powershell
$env:PORT="8090"
.\START.cmd
```
Then open http://127.0.0.1:8090/. The built website uses relative /api requests.

## Try the project
1. Add income of ₹5,000 (status Completed).
2. Add expense of ₹1,000 (status Completed).
3. Dashboard balance should be ₹4,000 in a fresh database.
4. Open Transactions, edit the expense to ₹1,500; balance should be ₹3,500.
5. Delete that expense; balance should return to ₹5,000.
6. Open Profile, set monthly expense limit to ₹2,000, and Save Changes.
7. Add an expense for this month; view Insights and Reports.
8. Stop and restart the server; verify that data remains.
You can also inspect JSON at /api/all, /api/summary and /api/insights.
Pending transactions appear in history but do not affect completed totals/charts.

## Use MySQL instead of H2 (optional)
1. Install MySQL Server and start the service. Workbench is optional.
2. Open MySQL Workbench as your admin user and run Backend/mysql-setup.sql.
3. Create a dedicated local MySQL user with privileges limited to smartspend.*.
4. Copy Backend/database.properties.example to Backend/database.properties.
5. Uncomment and fill db.url, db.user and db.password. Never upload the real file to GitHub.
   The URL is jdbc:mysql://localhost:3306/smartspend.
6. Restart START.cmd. Startup will identify the database as MySQL. Java creates the tables.
7. Add records and run SELECT * FROM transactions; in Workbench (select the smartspend schema).
This starts a separate database; existing H2 records will not migrate automatically.
The MySQL Connector/J library is included; MySQL server installation and credentials are yours.
H2 mode was tested here; a live MySQL server was not available for testing.

## Edit Java code
Backend/src/com/smartspend contains six ordinary Java files:
- Transaction.java and Profile.java — objects/data fields (records).
- Database.java — JDBC connection and SQL table setup.
- TransactionRepository.java — SQL INSERT, SELECT, UPDATE, DELETE; PreparedStatement placeholders.
- FinanceService.java — Java business logic, validation, balances, budget and spending analysis.
- BudgetServer.java — JDK HttpServer, request routing, JSON, and serving the built frontend.

Edit the Java files then open PowerShell in Backend:
```powershell
.\build.cmd
.\run.cmd
```
A JDK (not just JRE) is necessary to rebuild. The compiled jar is already provided.
Libraries in Backend/lib: H2, MySQL Connector/J, Gson (JSON conversion).

## Edit React code
Install Node.js (20+ recommended) if you need to change/build the UI.
Open a second terminal in Frontend (the folder containing package.json):
```powershell
npm ci
npm run dev
```
Keep START.cmd running on port 8085. Vite opens http://127.0.0.1:5173/ and proxies
/api requests to Java. If you change the backend port, update the proxy in vite.config.ts.
After editing, run `npm run build` to regenerate Frontend/dist. The Java-hosted site
on port 8085 will use the new build.
The original mock data is removed; there is no fake financial-data fallback.

## Features
- Add, list, edit, delete, search, filter and sort transactions.
- Amount, description, type, category, date and pending/completed status.
- Completed income / expenses / balance / savings rate and charts.
- Persistent profile and monthly expense limit; alert at 80% usage.
- CSV export and browser Print / Save as PDF.
- Rule-based Java spending analysis and question/answer advisor. Historical forecast
  is the mean monthly spending for recorded prior months containing completed expenses.
  No external AI model, chatbot API key, or fabricated recommendation is used.
- Single-user editing mode is local only. No authentication or banking connections.
  See DEPLOY.md for a separate read-only cloud demo with fictional data.
  Never expose local personal financial data online.

## API overview
GET /api/test                      health check
GET /api/all                       list transactions
POST /api/add                      add a new transaction
GET /api/transactions/{id}         read one transaction
PUT /api/transactions/{id}         edit a transaction (full JSON body)
DELETE /api/transactions/{id}      delete
GET /api/balance                   numeric balance
GET /api/summary                   income, expense, balance, savingsRate
GET /api/profile                   local profile and budget
PUT /api/profile                   save profile and budget
GET /api/insights                  actual data-driven analysis
POST /api/advisor                  rule-based response to {"question":"How much did I spend this month?"}

Example POST /api/add JSON:
```json
{"type":"expense","amount":125.50,"description":"Lunch","category":"Food","date":"2026-12-28","status":"completed"}
```
Use Content-Type: application/json for POST/PUT. HTTP 400 = invalid data,
404 = not found, 405 = wrong method, 500 = database error.

## Interview explanation
React collects transaction information. It sends JSON to the Java backend's HTTP endpoints.
Java validates the object, and the repository uses JDBC PreparedStatement and SQL to store/retrieve
records. The service uses loops and BigDecimal to calculate accurate totals. React displays the
returned data. CRUD stands for Create, Read, Update and Delete. The advisor uses transparent
Java rules, so it is not a trained ML or generative AI system. The project name uses the original
SmartSpend AI branding, but do not claim a machine learning feature or MySQL use unless you actually configure it.

## Troubleshooting
- ECONNREFUSED: run START.cmd and leave it open; check its output and correct port.
- 'java' not recognized: install JDK 17+ and open a new terminal.
- Port occupied: set PORT to 8090 as above.
- npm ENOENT: open Frontend, where package.json is located (not SmartSpend-AI).
- MySQL connection failed: check MySQL service, database name, username/password in database.properties.
- Do not replace Java files with Spring Boot code; neither Maven nor H2 console is needed.

## Public portfolio demonstration
See [DEPLOY.md](DEPLOY.md) for the Docker-based Render deployment. It uses a separate read-only sample database; the private local MySQL application remains fully editable.
