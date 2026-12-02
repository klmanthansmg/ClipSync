@echo off
REM Starts ClipSync. Keep the "lib" folder next to ClipSync.jar.
java -jar ClipSync.jar
if errorlevel 1 pause
