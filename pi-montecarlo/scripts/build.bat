@echo off
rem Compiles main and test sources into out\ (needs a JDK 17 or newer).
cd /d "%~dp0.."
where javac >nul 2>nul || (echo ERROR: javac not found. Install a JDK 17 or 21. & exit /b 1)
if exist out rmdir /s /q out
mkdir out\main out\test
javac --release 17 -Xlint:all -d out\main src\main\java\pi\*.java || exit /b 1
javac --release 17 -Xlint:all -cp out\main -d out\test src\test\java\pi\*.java || exit /b 1
echo Build OK -^> out\
