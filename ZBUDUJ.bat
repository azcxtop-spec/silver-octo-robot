@echo off
cd /d %~dp0
call gradlew.bat build
if exist build\libs explorer build\libs
pause
