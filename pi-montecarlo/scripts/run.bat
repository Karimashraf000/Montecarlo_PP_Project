@echo off
cd /d "%~dp0.."
if not exist out\main call scripts\build.bat || exit /b 1
java -cp out\main pi.Main %*
