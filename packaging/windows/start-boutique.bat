@echo off
setlocal
rem ============================================================
rem  Boutique - demarrage du serveur embarque (Tomcat + JRE)
rem  Positionne l'environnement, demarre Tomcat, attend que le
rem  port reponde puis ouvre le navigateur sur l'application.
rem ============================================================

rem Racine d'installation = dossier de ce script (se termine par \)
set "BOUTIQUE_HOME=%~dp0"

rem JRE et Tomcat embarques
set "JRE_HOME=%BOUTIQUE_HOME%jre"
set "CATALINA_HOME=%BOUTIQUE_HOME%tomcat"
set "CATALINA_BASE=%BOUTIQUE_HOME%tomcat"

rem Emplacement de la base H2 : fixe, dans C:\Boutique\data (slashes pour H2/JDBC)
set "BOUTIQUE_SLASH=%BOUTIQUE_HOME:\=/%"
set "CATALINA_OPTS=-DBOUTIQUE_DB_URL=jdbc:h2:file:%BOUTIQUE_SLASH%data/boutique;DB_CLOSE_DELAY=-1"

if not exist "%BOUTIQUE_HOME%data" mkdir "%BOUTIQUE_HOME%data"

rem Si le serveur repond deja, ne pas le relancer : ouvrir directement.
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient).Connect('127.0.0.1',8080); exit 0 } catch { exit 1 }" >nul 2>&1
if %ERRORLEVEL%==0 (
    echo Le serveur Boutique est deja demarre.
    start "" "http://localhost:8080"
    goto :eof
)

echo Demarrage du serveur Boutique...
call "%CATALINA_HOME%\bin\catalina.bat" start

rem Attendre que le port 8080 reponde (max ~60s)
set /a TRIES=0
:waitloop
set /a TRIES+=1
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient).Connect('127.0.0.1',8080); exit 0 } catch { exit 1 }" >nul 2>&1
if %ERRORLEVEL%==0 goto ready
if %TRIES% GEQ 60 goto timeout
powershell -NoProfile -Command "Start-Sleep -Seconds 1" >nul 2>&1
goto waitloop

:timeout
echo Le serveur met plus de temps que prevu a demarrer.
echo Ouvrez http://localhost:8080 manuellement si besoin.
start "" "http://localhost:8080"
goto :eof

:ready
echo Serveur pret. Ouverture du navigateur...
start "" "http://localhost:8080"
goto :eof
