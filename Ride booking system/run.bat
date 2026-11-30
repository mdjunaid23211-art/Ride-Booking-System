@echo off
setlocal
echo ============================================
echo  Ride Booking System - Compile and Run
echo ============================================
if not exist out mkdir out
powershell -NoProfile -ExecutionPolicy Bypass -Command "$files = (Get-ChildItem -Path 'src' -Recurse -Filter '*.java').FullName; javac --release 17 -encoding UTF-8 -d out $files; exit $LASTEXITCODE"
if %errorlevel% neq 0 (
    echo Compilation failed! Make sure Java 17 or newer JDK is installed.
    pause
    exit /b 1
)
echo Compilation successful! Starting RideFlow...
java -cp out com.ridebooking.Main
