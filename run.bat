@echo off
setlocal
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo JDK not found. Install JDK 8+ or add JAVA_HOME\bin to PATH.
    pause
    exit /b 1
)

if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -cp "out;lib\*" -d out @sources.txt
if errorlevel 1 (
    del sources.txt
    echo Compilation failed.
    pause
    exit /b 1
)
del sources.txt

java -cp "out;lib\*" railway.Main
pause
