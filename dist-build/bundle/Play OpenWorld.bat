@echo off
setlocal
cd /d "%~dp0"
if not exist "jre\bin\javaw.exe" (
  echo Bundled Java runtime not found. Please extract the whole ZIP folder first.
  pause
  exit /b 1
)
start "OpenWorld" "jre\bin\javaw.exe" -Xmx1024m -Dfile.encoding=UTF-8 -jar "OpenWorld.jar"
