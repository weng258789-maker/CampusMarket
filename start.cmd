@echo off
setlocal
cd /d "%~dp0"
if not defined PORT set "PORT=18086"
echo Campus Market    http://127.0.0.1:%PORT%/
echo Open the URL above after startup. Press Ctrl+C here to stop.
if not exist "campus-market.jar" (
  echo Missing campus-market.jar. Run Maven package and copy target\campus-market.jar here.
  pause
  exit /b 1
)
if exist "%JAVA_HOME%\bin\java.exe" (
  "%JAVA_HOME%\bin\java.exe" -jar campus-market.jar
) else (
  java -jar campus-market.jar
)
if errorlevel 1 pause
