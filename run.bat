@echo off
echo ====================================================
echo   Building Smart CPU Scheduler Simulator...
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

echo.
echo ====================================================
echo   Starting Smart CPU Scheduler Simulator...
echo ====================================================
echo.

:: Run the application
java -cp bin Main

pause
