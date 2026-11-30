@echo off
setlocal EnableExtensions
rem ============================================================
rem  Boutique - restauration de la base en une commande
rem  Arrete le serveur, liste les sauvegardes disponibles,
rem  demande laquelle restaurer, puis remet la base dans cet
rem  etat. L'etat courant est d'abord copie (fichier
rem  *-pre-restore-*) comme filet de securite.
rem
rem  A lancer APPLI ARRETEE : le fichier H2 ne doit pas etre
rem  ouvert pendant la restauration.
rem ============================================================

set "BOUTIQUE_HOME=%~dp0"

rem JRE embarque (on neutralise un JAVA_HOME systeme eventuel)
set "JAVA_HOME="
set "JRE_HOME=%BOUTIQUE_HOME%jre"
set "JAVA=%JRE_HOME%\bin\java.exe"
set "CATALINA_HOME=%BOUTIQUE_HOME%tomcat"
set "CATALINA_BASE=%BOUTIQUE_HOME%tomcat"

rem Emplacement de la base, identique a start-boutique.bat
set "BOUTIQUE_SLASH=%BOUTIQUE_HOME:\=/%"
set "BOUTIQUE_DB_URL=jdbc:h2:file:%BOUTIQUE_SLASH%data/boutique;DB_CLOSE_DELAY=-1"

echo ============================================================
echo  Restauration de la base Boutique
echo ============================================================
echo.
echo Arret du serveur (si en cours)...
if exist "%BOUTIQUE_HOME%stop-boutique.bat" call "%BOUTIQUE_HOME%stop-boutique.bat" >nul 2>&1

rem --- Localiser les classes de l'application (pur JDK, sans Tomcat) ---
set "TMPDIR=%TEMP%\boutique-restore"
set "CP=%BOUTIQUE_HOME%tomcat\webapps\ROOT\WEB-INF\classes"
if not exist "%CP%\com\enokdev\boutique\backup\BackupCli.class" (
    echo Preparation des outils de restauration...
    if exist "%TMPDIR%" rmdir /s /q "%TMPDIR%"
    mkdir "%TMPDIR%"
    copy /y "%BOUTIQUE_HOME%tomcat\webapps\ROOT.war" "%TMPDIR%\ROOT.zip" >nul
    powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath '%TMPDIR%\ROOT.zip' -DestinationPath '%TMPDIR%\root' -Force"
    set "CP=%TMPDIR%\root\WEB-INF\classes"
)

if not exist "%JAVA%" (
    echo [ERREUR] Java embarque introuvable : %JAVA%
    pause
    exit /b 1
)

echo.
"%JAVA%" -cp "%CP%" com.enokdev.boutique.backup.BackupCli list
echo.
set "CHOIX="
set /p CHOIX="Numero de la sauvegarde a restaurer (Entree pour annuler) : "
if "%CHOIX%"=="" (
    echo Restauration annulee.
    call :cleanup
    pause
    exit /b 0
)

rem --- N'accepter qu'un numero (evite toute injection via set /p) ---
echo %CHOIX%| findstr /r "^[0-9][0-9]*$" >nul
if errorlevel 1 (
    echo Saisie invalide : un numero est attendu.
    call :cleanup
    pause
    exit /b 1
)

"%JAVA%" -cp "%CP%" com.enokdev.boutique.backup.BackupCli restore %CHOIX%
set "RC=%ERRORLEVEL%"

call :cleanup

echo.
if "%RC%"=="0" (
    echo Restauration terminee. Relancez Boutique depuis le raccourci habituel.
) else (
    echo La restauration a echoue (code %RC%^). La base n'a pas ete modifiee si
    echo le numero etait invalide.
)
pause
exit /b %RC%

rem --- Nettoyage du dossier temporaire d'extraction eventuel ---
:cleanup
if defined TMPDIR if exist "%TMPDIR%" rmdir /s /q "%TMPDIR%" >nul 2>&1
goto :eof
