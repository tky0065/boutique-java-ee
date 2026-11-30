@echo off
setlocal EnableExtensions
rem ============================================================
rem  Boutique - desinstallation propre
rem  Arrete le serveur, supprime les raccourcis, puis efface
rem  C:\Boutique (y compris ce script via une copie temporaire).
rem ============================================================

set "TARGET=C:\Boutique"

rem --- Elevation en administrateur (necessaire pour effacer C:\Boutique) ---
net session >nul 2>&1
if not %ERRORLEVEL%==0 (
    echo Demande des droits administrateur...
    powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

echo Arret du serveur...
if exist "%TARGET%\stop-boutique.bat" call "%TARGET%\stop-boutique.bat" >nul 2>&1

echo Suppression des raccourcis...
del /f /q "%USERPROFILE%\Desktop\Boutique.lnk" >nul 2>&1
del /f /q "%ProgramData%\Microsoft\Windows\Start Menu\Programs\Boutique.lnk" >nul 2>&1
del /f /q "%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup\Boutique.lnk" >nul 2>&1

echo Suppression de %TARGET% ...
rem Deleguer la suppression a une copie temporaire pour pouvoir
rem effacer le dossier qui contient ce script.
set "CLEAN=%TEMP%\boutique-uninstall-%RANDOM%.bat"
> "%CLEAN%" echo @echo off
>>"%CLEAN%" echo ping -n 3 127.0.0.1 ^>nul
>>"%CLEAN%" echo rmdir /s /q "%TARGET%"
>>"%CLEAN%" echo del /f /q "%%~f0"
start "" /min cmd /c "%CLEAN%"

echo Desinstallation terminee.
exit /b 0
