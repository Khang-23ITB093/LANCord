@echo off
setlocal enabledelayedexpansion
title LANCord Client v2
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

rem Start Client UI v2 in background without black window
start "" "%JAVA_BIN%" -Djava.net.preferIPv4Stack=true -Dlancord.ui=v2 -jar "target\LANCord.jar" v2 %*
exit /b 0
