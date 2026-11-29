@echo off
REM IW2DPO - MumlaMonitor: installa l'APK e concede i permessi speciali via USB.
REM Android non permette a un'app di concedersi da sola "Mostra sopra altre app":
REM questo script lo fa dal PC, senza toccare la radio.
set ADB=C:\platform-tools\adb.exe
if not exist "%ADB%" set ADB=adb
set PKG=it.iw2dpo.mumlamonitor
set APK=%~dp0app\build\outputs\apk\debug\app-debug.apk

echo Attendo la radio collegata in USB...
"%ADB%" wait-for-device
if exist "%APK%" (
  echo Installo MumlaMonitor...
  "%ADB%" install -r "%APK%"
)
echo Concedo il permesso Mostra sopra altre app...
"%ADB%" shell appops set %PKG% SYSTEM_ALERT_WINDOW allow
echo Escludo MumlaMonitor dall'ottimizzazione batteria...
"%ADB%" shell dumpsys deviceidle whitelist +%PKG%
echo Avvio MumlaMonitor...
"%ADB%" shell am start -n %PKG%/.MainActivity
echo.
echo Verifica - deve comparire "allow":
"%ADB%" shell appops get %PKG% SYSTEM_ALERT_WINDOW
pause
