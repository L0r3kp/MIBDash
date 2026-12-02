@echo off
rem MIBDash - symulator licznika na PC (wymaga Javy 8 lub nowszej)
cd /d "%~dp0"
where java >nul 2>nul || (echo Brak Javy. Zainstaluj: https://adoptium.net  - Temurin JRE 21 & pause & exit /b 1)
java -Dmibdash.root="%~dp0dane" -jar MIBDash_Symulator.jar
if errorlevel 1 pause
