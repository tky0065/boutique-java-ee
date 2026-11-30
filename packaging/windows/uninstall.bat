@echo off
setlocal EnableExtensions
rem ============================================================
rem  Boutique - desinstallation
rem  Arrete le serveur, SAUVEGARDE la base de donnees, supprime
rem  les raccourcis, puis efface C:\Boutique.
rem ============================================================

set "TARGET=C:\Boutique"

rem --- Elevation en administrateur (necessaire pour effacer C:\Boutique) ---
net session >nul 2>&1
if not %ERRORLEVEL%==0 (
    echo Demande des droits administrateur...
    powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    exit /b
)

echo ============================================================
echo  Desinstallation de Boutique
echo ============================================================
echo ATTENTION : la base de donnees (vos ventes, produits, etc.)
echo sera sauvegardee puis C:\Boutique sera supprime.
choice /C ON /N /M "Confirmer la desinstallation ? [O]ui / [N]on : "
if not %ERRORLEVEL%==1 (
    echo Desinstallation annulee.
    pause
    exit /b 0
)

echo Arret du serveur...
if exist "%TARGET%\stop-boutique.bat" call "%TARGET%\stop-boutique.bat" >nul 2>&1
rem Forcer l'arret de tout java.exe lance depuis le dossier cible (liberer les verrous)
powershell -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { $_.ExecutablePath -like 'C:\Boutique\*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }" >nul 2>&1

rem --- Sauvegarde de la base de donnees avant suppression ---
if exist "%TARGET%\data\boutique.mv.db" (
    for /f "usebackq delims=" %%D in (`powershell -NoProfile -Command "[Environment]::GetFolderPath('Desktop')"`) do set "DESKTOP=%%D"
    if not defined DESKTOP set "DESKTOP=%USERPROFILE%\Desktop"
    for /f "usebackq delims=" %%S in (`powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmmss"`) do set "STAMP=%%S"
    set "BACKUP=%DESKTOP%\Boutique-sauvegarde-%STAMP%"
    echo Sauvegarde de la base dans "%BACKUP%" ...
    mkdir "%BACKUP%" >nul 2>&1
    copy /y "%TARGET%\data\boutique.mv.db" "%BACKUP%\" >nul 2>&1
)

echo Suppression des raccourcis...
for /f "usebackq delims=" %%D in (`powershell -NoProfile -Command "[Environment]::GetFolderPath('Desktop')"`) do set "DT=%%D"
if defined DT del /f /q "%DT%\Boutique.lnk" >nul 2>&1
del /f /q "%USERPROFILE%\Desktop\Boutique.lnk" >nul 2>&1
del /f /q "%ProgramData%\Microsoft\Windows\Start Menu\Programs\Boutique.lnk" >nul 2>&1
del /f /q "%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup\Boutique.lnk" >nul 2>&1

echo Suppression de %TARGET% ...
rem Deleguer la suppression a une copie temporaire (pour pouvoir effacer
rem le dossier qui contient ce script). La copie attend, reessaie, puis
rem se supprime elle-meme.
set "CLEAN=%TEMP%\boutique-uninstall-%RANDOM%.bat"
> "%CLEAN%" echo @echo off
>>"%CLEAN%" echo cd /d "%TEMP%"
>>"%CLEAN%" echo set /a N=0
>>"%CLEAN%" echo :retry
>>"%CLEAN%" echo ping -n 3 127.0.0.1 ^>nul
>>"%CLEAN%" echo rmdir /s /q "%TARGET%" ^>nul 2^>^&1
>>"%CLEAN%" echo if exist "%TARGET%" ^(
>>"%CLEAN%" echo   set /a N+=1
>>"%CLEAN%" echo   if %%N%% LSS 10 goto retry
>>"%CLEAN%" echo ^)
>>"%CLEAN%" echo del /f /q "%%~f0"
start "" /min cmd /c "%CLEAN%"

echo Desinstallation terminee. Une sauvegarde de la base a ete conservee
echo sur le Bureau (si une base existait).
pause
exit /b 0
