@echo off
cd /d "%~dp0"
where javac >nul 2>&1
if errorlevel 1 (
  echo Install JDK 17 or newer and ensure javac is on PATH.
  exit /b 1
)
if not exist out mkdir out
javac --release 17 -encoding UTF-8 -cp "lib/*" -d out src\com\smartspend\*.java
if errorlevel 1 exit /b 1
jar --create --file smartspend-backend.jar --main-class com.smartspend.BudgetServer -C out .
if errorlevel 1 exit /b 1
echo Java backend built successfully.
