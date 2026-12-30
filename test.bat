@echo off
setlocal
pushd "%~dp0" || exit /b 1
call build.bat || goto fail
set "out=build\tests-%RANDOM%-%RANDOM%"
mkdir "%out%" || goto fail
javac --release 17 -encoding UTF-8 -Xlint:all -cp Firewatch.jar -d "%out%" test\firefly\engine\*.java test\firefly\play\*.java test\firefly\ui\*.java || goto fail
for %%T in (engine.MechanicsTest engine.TalentTest engine.EclipseTest engine.MechanismTest engine.SpiritTest engine.TrialTest play.LargeStageTest play.BoundaryTest play.UpdateTest play.PlaythroughTest play.ReplayProbe play.SpiritReplayTest play.TrialReplayTest play.TrialPlaytest ui.MusicTest ui.InterfaceTest ui.TrainingInterfaceTest ui.GardenInterfaceTest ui.ExpeditionInterfaceTest ui.SpiritInterfaceTest ui.TrialInterfaceTest) do (
  java -Djava.awt.headless=true -cp "Firewatch.jar;%out%" firefly.%%T
  if errorlevel 1 goto fail
)
echo All tests passed.
popd
exit /b 0
:fail
echo Test or compilation failed.
popd
exit /b 1
