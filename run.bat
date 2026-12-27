@echo off
setlocal
pushd "%~dp0" || exit /b 1
if not exist "Firewatch.jar" call build.bat
if not exist "Firewatch.jar" goto fail
java -jar Firewatch.jar
if errorlevel 1 goto fail
popd
exit /b 0
:fail
echo Game could not start. Please use Java 17 or newer.
pause
popd
exit /b 1
