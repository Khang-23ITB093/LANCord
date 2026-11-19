@echo off
setlocal enabledelayedexpansion
title LANCord Server
cd /d "%~dp0"

rem Check JAR existence
if not exist "target\LANCord.jar" (
    echo [ERROR] Not found target\LANCord.jar!
    pause
    exit /b 1
)

rem Determine java or javaw
set "JAVA_BIN=javaw"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" (
    set "JAVA_BIN=%JAVA_HOME%\bin\javaw.exe"
)

rem Start Server Console
start "" "%JAVA_BIN%" -jar "target\LANCord.jar" server %*
exit /b 0
