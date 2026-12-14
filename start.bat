@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul
cd /d "%~dp0"

set "JDK_BIN="
set "JAVAC_EXE="
set "JAVA_EXE=java"
set "JAVAW_EXE=javaw"
set "USE_JAR="

if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" set "JDK_BIN=%JAVA_HOME%\bin"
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
    for /d %%P in ("C:\Program Files\Microsoft\jdk*") do if exist "%%P\bin\javac.exe" set "JDK_BIN=%%P\bin"
)
if not defined JDK_BIN (
    for /d %%P in ("C:\Program Files\Eclipse Adoptium\jdk*") do if exist "%%P\bin\javac.exe" set "JDK_BIN=%%P\bin"
)
if not defined JDK_BIN (
    for /d %%P in ("C:\Program Files\Java\jdk*") do if exist "%%P\bin\javac.exe" set "JDK_BIN=%%P\bin"
)
if not defined JDK_BIN (
    for /d %%P in ("C:\Program Files\Zulu\zulu*") do if exist "%%P\bin\javac.exe" set "JDK_BIN=%%P\bin"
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
    echo [Online Bank] No JDK found. Falling back to prebuilt dist\OnlineBank.jar
    where java >nul 2>nul
    if !errorlevel! neq 0 (
        echo.
        echo [ERROR] Java is not installed or not in PATH.
        echo Please install a JDK or JRE ^(Java 8 or newer^), for example:
        echo   https://adoptium.net/
        echo Then run start.bat again.
        pause
        exit /b 1
    )
    if not exist "dist\OnlineBank.jar" (
        echo.
        echo [ERROR] dist\OnlineBank.jar not found and no JDK available to compile.
        echo Please install a JDK ^(Java 8 or newer^) from https://adoptium.net/
        pause
        exit /b 1
    )
    set "USE_JAR=1"
)

if defined USE_JAR (
    set "RUN_ARGS=-jar dist\OnlineBank.jar"
) else (
    set "RUN_ARGS=-cp out com.onlinebank.Main"
)

if /i "%~1"=="--cli" (
    "%JAVA_EXE%" -Dfile.encoding=UTF-8 !RUN_ARGS! --cli
    if !errorlevel! neq 0 pause
) else (
    echo [Online Bank] Launching Swing GUI...
    start "" "%JAVAW_EXE%" -Dfile.encoding=UTF-8 !RUN_ARGS! %*
)

endlocal