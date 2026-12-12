@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul
cd /d "%~dp0"

set "JDK_BIN="
set "JAVAC_EXE="
set "JAVA_EXE=java"
set "JAVAW_EXE=javaw"

if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" (
        set "JDK_BIN=%JAVA_HOME%\bin"
    )
)

if not defined JDK_BIN (
    where javac >nul 2>nul
    if !errorlevel! equ 0 (
        for /f "delims=" %%i in ('where javac') do (
            if not defined JAVAC_EXE set "JAVAC_EXE=%%i"
        )
        for %%i in ("!JAVAC_EXE!") do set "JDK_BIN=%%~dpi"
        if "!JDK_BIN:~-1!"=="\" set "JDK_BIN=!JDK_BIN:~0,-1!"
    )
)

if not defined JDK_BIN (
    for /d %%P in ("C:\Program Files\Microsoft\jdk*") do (
        if exist "%%P\bin\javac.exe" set "JDK_BIN=%%P\bin"
    )
)
if not defined JDK_BIN (
    for /d %%P in ("C:\Program Files\Eclipse Adoptium\jdk*") do (
        if exist "%%P\bin\javac.exe" set "JDK_BIN=%%P\bin"
    )
)
if not defined JDK_BIN (
    for /d %%P in ("C:\Program Files\Java\jdk*") do (
        if exist "%%P\bin\javac.exe" set "JDK_BIN=%%P\bin"
    )
)
if not defined JDK_BIN (
    for /d %%P in ("C:\Program Files\Zulu\zulu*") do (
        if exist "%%P\bin\javac.exe" set "JDK_BIN=%%P\bin"
    )
)

if defined JDK_BIN (
    set "JAVAC_EXE=%JDK_BIN%\javac.exe"
    set "JAVA_EXE=%JDK_BIN%\java.exe"
    set "JAVAW_EXE=%JDK_BIN%\javaw.exe"
)

if defined JAVAC_EXE (
    echo [Online Bank] Compiling Java sources...
    if not exist "out" mkdir "out"
    dir /s /b "src\*.java" > "%TEMP%\online_bank_sources.txt"
    "%JAVAC_EXE%" -encoding UTF-8 -d out "@%TEMP%\online_bank_sources.txt"
    set "COMPILE_ERR=!errorlevel!"
    del "%TEMP%\online_bank_sources.txt" >nul 2>nul
    if !COMPILE_ERR! neq 0 (
        echo.
        echo [ERROR] Compilation failed. Please check the Java source code.
        pause
        exit /b 1
    )
) else (
    if not exist "out\com\onlinebank\Main.class" (
        echo [ERROR] javac.exe not found and out\ is not compiled yet.
        echo Please install JDK 11+ or compile the project in your IDE first.
        pause
        exit /b 1
    )
    where java >nul 2>nul
    if !errorlevel! neq 0 (
        echo [ERROR] Java runtime not found. Please install JDK or JRE.
        pause
        exit /b 1
    )
)

if /i "%~1"=="--cli" (
    "%JAVA_EXE%" -Dfile.encoding=UTF-8 -cp out com.onlinebank.Main --cli
    if !errorlevel! neq 0 pause
) else (
    echo [Online Bank] Launching Swing GUI...
    start "" "%JAVAW_EXE%" -Dfile.encoding=UTF-8 -cp out com.onlinebank.Main %*
)

endlocal