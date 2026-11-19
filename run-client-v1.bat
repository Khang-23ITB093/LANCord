@echo off
setlocal enabledelayedexpansion
title LANCord Client v1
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

rem Start Client UI v1 (Discord dark)
start "" "%JAVA_BIN%" -jar "target\LANCord.jar" %*
exit /b 0
