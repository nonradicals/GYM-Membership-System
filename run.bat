@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
if exist bin rmdir /s /q bin
if exist sources.txt del sources.txt
for /r src %%f in (*.java) do (
    set "p=%%f"
    echo "!p:\=/!">> sources.txt
)
javac --module-path lib\javafx --add-modules javafx.controls -d bin @sources.txt
if errorlevel 1 (
    del sources.txt
    echo Build failed.
    pause
    exit /b 1
)
del sources.txt
copy /y src\com\gym\ui\style.css bin\com\gym\ui\ > nul
java --module-path lib\javafx --add-modules javafx.controls -cp "bin;lib\postgresql-42.7.4.jar" com.gym.Main
