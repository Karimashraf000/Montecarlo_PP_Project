@echo off
cd /d "%~dp0.."
call scripts\build.bat || exit /b 1
java -cp out\main;out\test pi.TestRunner
