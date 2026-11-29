@echo off

REM Mumlamonitor install APK and grant special permissions via USB.
REM Launch this script from Windows Explorer

set ADB=C:\platform-tools\adb.exe
if not exist "%ADB%" set ADB=adb
set PKG=it.iw2dpo.mumlamonitor
set APK=%~dp0app\build\outputs\apk\debug\mumla_monitor.apk

echo Wait for the device connected to the USB.........
"%ADB%" wait-for-device
if exist "%APK%" (
  echo Install MumlaMonitor...
  "%ADB%" install -r "%APK%"
)
echo Grant special permissions...
"%ADB%" shell appops set %PKG% SYSTEM_ALERT_WINDOW allow
echo Escludo MumlaMonitor dall'ottimizzazione batteria...
"%ADB%" shell dumpsys deviceidle whitelist +%PKG%
echo Start MumlaMonitor...
"%ADB%" shell am start -n %PKG%/.MainActivity
echo.
echo Verifica - deve comparire "allow":
"%ADB%" shell appops get %PKG% SYSTEM_ALERT_WINDOW
pause
