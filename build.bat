@echo off
REM ============================================================
REM  ClipSync - compile the sources and build ClipSync.jar
REM  Needs JDK 11 or newer (javac and jar on the PATH)
REM ============================================================
if exist out rmdir /s /q out
mkdir out
javac --release 11 -encoding UTF-8 -d out -cp "lib/*" src\*.java
if errorlevel 1 (
    echo.
    echo Build FAILED. Check that the JDK is installed: javac -version
    pause
    exit /b 1
)
jar cfm ClipSync.jar manifest.txt -C out .
echo.
echo Build successful: ClipSync.jar
pause
