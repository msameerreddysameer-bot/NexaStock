@echo off
setlocal enabledelayedexpansion

set APP_NAME=NexaStock
set APP_VERSION=1.0.0
set MAIN_CLASS=com.gadgetgalaxy.main.Main
set JAR_NAME=nexastock-java-desktop-1.0-SNAPSHOT.jar
set ICON_PATH=src\main\resources\icons\nexastock.ico

echo Building executable fat JAR...
call mvn -B clean package
if errorlevel 1 exit /b 1

if exist target\jpackage-input rmdir /s /q target\jpackage-input
mkdir target\jpackage-input
if not exist dist mkdir dist
copy /Y "target\%JAR_NAME%" target\jpackage-input\ >nul

set ICON_ARG=
if exist "%ICON_PATH%" set ICON_ARG=--icon "%ICON_PATH%"

echo Creating Windows .exe installer (requires WiX Toolset 3.x)...
jpackage ^
  --type exe ^
  --name "%APP_NAME%" ^
  --app-version "%APP_VERSION%" ^
  --input target\jpackage-input ^
  --main-jar "%JAR_NAME%" ^
  --main-class "%MAIN_CLASS%" ^
  --dest dist ^
  --win-dir-chooser ^
  --win-menu ^
  --win-shortcut ^
  %ICON_ARG%

if errorlevel 1 exit /b 1
echo Done! Installer created in dist\%APP_NAME%-%APP_VERSION%.exe
endlocal
