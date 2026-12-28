# Deploy the public portfolio demo to Render

The public version is a read-only demonstration, using fictional sample data from
a separate in-memory H2 database. Visitors can explore the dashboard, reports,
search/filter, insights and rule-based advisor. They cannot change the records.
It does not use the MySQL database on your computer or any saved local profile.
Your local application continues to support full CRUD and MySQL.

## Upload deployment files
Apply the update by copying its contents into the existing SmartSpend-AI folder.
Merge folders and replace matching files (do not delete Backend/data or configuration).
Run these commands in PowerShell in the main project folder:

    git status --short
    git add Dockerfile .dockerignore DEPLOY.md README.md Backend/src/com/smartspend/Database.java Backend/src/com/smartspend/BudgetServer.java Backend/smartspend-backend.jar Frontend/src
    git diff --cached --name-only
    git commit -m "Prepare safe public portfolio demo"
    git push origin main

Never commit Backend/database.properties, Backend/data/, .env files, private records,
or passwords. The Dockerfile rebuilds both applications from source; no need to
force-add Frontend/dist.

## Render
1. Go to https://dashboard.render.com/ and sign in.
2. Choose New > Web Service, then connect your GitHub repository
   smadhu1230/SmartSpend-AI (branch main).
3. Settings: Name smartspend-ai (or another available name); Language Docker;
   Root Directory blank; Dockerfile Path ./Dockerfile; Instance Type Free.
4. Do not enter your MySQL credentials. The Dockerfile sets PUBLIC_DEMO=true
   and serves the app on the PORT provided by Render (default 10000).
5. Create the web service and wait for a successful build and deployment.
6. Open the onrender.com URL Render gives you. Check all five pages and the
   sample advisor. Confirm editing is disabled. /api/test should return JSON.
7. Add that live link and GitHub link to your resume.

Render free services may sleep after 15 minutes without traffic, wake slowly,
and lose their filesystem on restart. This demo is intentionally reset at startup.
See https://render.com/docs/free and https://render.com/docs/docker.

## Local use
Run START.cmd exactly as before. Do not set PUBLIC_DEMO in your local terminal.
Your existing Backend/database.properties continues to use MySQL.
The public demo is not multi-user authentication or a production finance service.
