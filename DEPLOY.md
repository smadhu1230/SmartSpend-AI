# Upgrade the existing Render web service to private user accounts

The former public read-only demo is replaced by account registration and sign-in.
The updated local version and hosted version both allow CRUD for the signed-in account.
The hosted database must be separately provisioned; the code is not yet deployed.

## 1. Create a persistent MySQL-compatible cloud database
A student-friendly option is TiDB Cloud Starter (MySQL-compatible), which has
a free quota subject to provider limits. It uses the existing MySQL Connector/J
driver and SQL. It is NOT the MySQL Server on your laptop. If you require actual
managed MySQL Server instead, use a paid provider or another authorised service.
Check your provider's current quota and price. Do not activate paid usage unless desired.

1. Create/sign in at https://tidbcloud.com/.
2. Create a Starter instance with MySQL compatibility; choose a nearby region.
3. Leave monthly spend limit at zero if that option is offered and you want a free quota.
4. Under Connect, obtain the generated database host, port, username and password.
5. In its SQL editor (or MySQL Workbench configured with TLS), run:

    CREATE DATABASE IF NOT EXISTS smartspend;

Use the exact provider-issued username (TiDB may include a cluster prefix).
Use the provider's recommended TLS settings and restricted database account if supported.
Never share credentials in chat or paste them into source code.

Official docs:
https://docs.pingcap.com/tidbcloud/serverless-limitations/
https://docs.pingcap.com/tidbcloud/connect-to-tidb-cluster-serverless/
https://docs.pingcap.com/tidbcloud/secure-connections-to-serverless-clusters/

## 2. Add Render environment variables BEFORE pushing the update
Open your existing SmartSpend-AI web service > Environment.
Add these variables using the actual connection details (the example is a placeholder):

    DB_URL=jdbc:mysql://YOUR_HOST:YOUR_PORT/smartspend?sslMode=VERIFY_IDENTITY
    DB_USER=YOUR_PROVIDER_DATABASE_USERNAME
    DB_PASSWORD=YOUR_PROVIDER_DATABASE_PASSWORD
    CLOUD_MODE=true

TiDB Cloud commonly uses port 4000; use the value in your Connect screen.
If the service has PUBLIC_DEMO=true from the old deployment, the new code ignores it;
remove it after the new deployment succeeds. Keep Docker, main, and health path /api/test.
The Dockerfile sets CLOUD_MODE=true, and the server refuses to start if its cloud DB
configuration is missing or does not specify verified TLS. Never disable TLS validation
to bypass connection problems. Save these values only in Render's environment settings.
https://render.com/docs/configure-environment-variables

## 3. Apply and push
Stop the local server. Extract the update and merge its folders into the main
SmartSpend-AI folder. Do not delete Backend/data or Backend/database.properties.
Restart locally first if desired; existing personal records are not attached to
new accounts, see README.md.

In PowerShell in the top project directory:

    git add Dockerfile .dockerignore DEPLOY.md README.md Backend/src Backend/test Backend/smartspend-backend.jar Frontend/src Frontend/index.html Frontend/public/favicon.ico
    git diff --cached --name-only
    git commit -m "Add private user accounts and SmartSpend branding"
    git push origin main

Check the file list for secrets before committing. Never force-add .env, database.properties
or personal database files. Render rebuilds from source automatically. You can also
choose Manual Deploy > Deploy latest commit in your existing web service.

## 4. Test after deployment
Open the existing onrender.com link. Register an account, create a sample transaction,
edit it, sign out and sign back in. Register a second account in a private browser window
and ensure it cannot view the first account's records. Test charts, reports and profile.
After a redeploy, verify account data and transactions are still present.
The cloud database is separate from the laptop database. Do not import private data.
A free web service can wake slowly after idle time; provider quota exhaustion can interrupt
availability. Persistent cloud database connectivity still needs verification in your account.

## 5. Known limitations
Portfolio implementation: not an audited production finance service. Password recovery,
email verification, MFA, account deletion and distributed rate limiting are not implemented.
Advise users to enter only fictional finance records and unique passwords.
