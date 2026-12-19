@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

rem JavaFX 21 needs Java 17+. Use JAVA_HOME when set, so an older java.exe on PATH is not picked up.
set "JAVAC=javac"
set "JAVA=java"
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" (
        set "JAVAC=%JAVA_HOME%\bin\javac"
        set "JAVA=%JAVA_HOME%\bin\java"
    )
)

if exist bin rmdir /s /q bin
if exist sources.txt del sources.txt
for /r src %%f in (*.java) do (
    set "p=%%f"
    echo "!p:\=/!">> sources.txt
)
"%JAVAC%" --module-path lib\javafx --add-modules javafx.controls -d bin @sources.txt
if errorlevel 1 (
    del sources.txt
    echo Build failed.
    pause
    exit /b 1
)
del sources.txt
copy /y src\com\gym\ui\style.css bin\com\gym\ui\ > nul
"%JAVA%" --module-path lib\javafx --add-modules javafx.controls -cp "bin;lib\postgresql-42.7.4.jar" com.gym.Main
