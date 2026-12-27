@echo off
setlocal
pushd "%~dp0" || exit /b 1
if not exist "build" mkdir "build"
set "out=build\app-%RANDOM%-%RANDOM%"
mkdir "%out%" || goto fail
javac -encoding UTF-8 --release 17 -Xlint:all -d "%out%" -sourcepath src src\firefly\Main.java || goto fail
jar --create --file Firewatch.jar --main-class firefly.Main -C "%out%" . -C resources . || goto fail
echo Built Firewatch.jar
popd
exit /b 0
:fail
echo Build failed. Check that a JDK 17 or newer is on PATH.
popd
exit /b 1
