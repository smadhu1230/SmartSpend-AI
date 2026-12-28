@echo off
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
  echo Java 17 or newer is required. Install a Java JDK and reopen the terminal.
  exit /b 1
)
if not exist smartspend-backend.jar (
  call build.cmd
  if errorlevel 1 exit /b 1
)
java -cp "smartspend-backend.jar;lib/*" com.smartspend.BudgetServer
