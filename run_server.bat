@echo off
echo ====================================================
echo   Building CPU Scheduler Simulator (One-Go Server)...
echo ====================================================

:: Create bin directory if it doesn't exist
if not exist bin mkdir bin

:: Compile the project
javac -d bin -sourcepath src src\Main.java

:: Check if compile was successful
if %errorlevel% neq 0 (
    echo.
    echo [ERROR] Compilation failed! Check your Java environment.
    pause
    exit /b %errorlevel%
)

:: Run the application with the auto-server argument
java -cp bin Main --server
