@echo off
setlocal EnableExtensions
rem ============================================================
rem  Boutique - installation en une commande (Windows)
rem  Decompresse l'application dans C:\Boutique, cree les
rem  raccourcis Bureau + Menu Demarrer, et (en option) le
rem  demarrage avec Windows.
rem
rem  Usage :
rem    install.bat            installation standard (demande pour
rem                           le demarrage avec Windows)
rem    install.bat /startup   installe aussi le demarrage avec Windows
rem                           sans poser de question
rem ============================================================

set "SRC=%~dp0"
set "TARGET=C:\Boutique"
set "PAYLOAD=%SRC%boutique-app.zip"
set "STARTUP_ARG=%~1"

rem --- Verifier la presence du payload ---
if not exist "%PAYLOAD%" (
    echo [ERREUR] Fichier d'application introuvable a cote de install.bat.
    echo Lancez install.bat depuis le dossier decompresse de l'archive.
    pause
    exit /b 1
)

rem --- Elevation en administrateur (necessaire pour ecrire dans C:\) ---
net session >nul 2>&1
if not %ERRORLEVEL%==0 (
    echo Demande des droits administrateur...
    if "%STARTUP_ARG%"=="" (
        powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
    ) else (
        powershell -NoProfile -Command "Start-Process -FilePath '%~f0' -ArgumentList '%STARTUP_ARG%' -Verb RunAs"
    )
    exit /b
)

echo ============================================================
echo  Installation de Boutique dans %TARGET%
echo ============================================================

rem --- Arreter une instance eventuellement en cours avant mise a jour ---
if exist "%TARGET%\stop-boutique.bat" (
    echo Arret d'une instance precedente...
    call "%TARGET%\stop-boutique.bat" >nul 2>&1
)

rem --- Nettoyer une ancienne appli explosee / cache de compilation JSP ---
if exist "%TARGET%\tomcat\webapps\ROOT" rmdir /s /q "%TARGET%\tomcat\webapps\ROOT" >nul 2>&1
if exist "%TARGET%\tomcat\work" rmdir /s /q "%TARGET%\tomcat\work" >nul 2>&1

rem --- Creer le dossier cible ---
if not exist "%TARGET%" mkdir "%TARGET%"

rem --- Decompresser le payload dans C:\Boutique ---
echo Decompression de l'application (cela peut prendre un moment)...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath '%PAYLOAD%' -DestinationPath '%TARGET%' -Force"
if not %ERRORLEVEL%==0 (
    echo [ERREUR] Echec de la decompression du payload.
    pause
    exit /b 1
)

rem --- Resoudre le Bureau (compatible redirection OneDrive) ---
set "DESKTOP=%USERPROFILE%\Desktop"
for /f "usebackq delims=" %%D in (`powershell -NoProfile -Command "[Environment]::GetFolderPath('Desktop')"`) do set "DESKTOP=%%D"

rem --- Creer les raccourcis Bureau + Menu Demarrer ---
echo Creation des raccourcis...
set "LAUNCH=%TARGET%\Boutique.vbs"
set "ICON=%TARGET%\tomcat\bin\tomcat11.exe"
if not exist "%ICON%" set "ICON=%SystemRoot%\System32\shell32.dll"

call :mkshortcut "%DESKTOP%\Boutique.lnk"
call :mkshortcut "%ProgramData%\Microsoft\Windows\Start Menu\Programs\Boutique.lnk"

rem --- Option : demarrer avec Windows ---
set "DO_STARTUP=N"
if /I "%STARTUP_ARG%"=="/startup" set "DO_STARTUP=Y"
if /I "%STARTUP_ARG%"=="/startup" goto dostartup

choice /C ON /N /T 15 /D N /M "Demarrer Boutique automatiquement avec Windows ? [O]ui / [N]on (defaut N) : "
if %ERRORLEVEL%==1 set "DO_STARTUP=Y"

:dostartup
if /I "%DO_STARTUP%"=="Y" (
    echo Activation du demarrage avec Windows...
    call :mkshortcut "%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup\Boutique.lnk"
)

echo.
echo ============================================================
echo  Installation terminee.
echo  Lancez Boutique depuis le raccourci du Bureau ou du
echo  menu Demarrer. Le navigateur s'ouvrira sur
echo  http://localhost:8080
echo ============================================================
pause
exit /b 0

rem --- Sous-routine : creer un raccourci .lnk vers le lanceur VBS ---
:mkshortcut
powershell -NoProfile -ExecutionPolicy Bypass -Command "try { $s=(New-Object -ComObject WScript.Shell).CreateShortcut('%~1'); $s.TargetPath='%LAUNCH%'; $s.WorkingDirectory='%TARGET%'; $s.IconLocation='%ICON%,0'; $s.Description='Demarrer la boutique'; $s.Save() } catch { Write-Host ('[AVERTISSEMENT] Raccourci non cree : ' + '%~1'); exit 1 }"
if not %ERRORLEVEL%==0 echo   (raccourci ignore : %~1)
goto :eof
