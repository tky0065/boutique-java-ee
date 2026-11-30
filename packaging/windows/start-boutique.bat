@echo off
setlocal
rem ============================================================
rem  Boutique - demarrage du serveur embarque (Tomcat + JRE)
rem  Execute par Boutique.vbs dans une fenetre MASQUEE : le
rem  serveur tourne en avant-plan de cette console cachee, il
rem  n'y a donc aucune fenetre que l'utilisateur puisse fermer
rem  par megarde. L'ouverture du navigateur est faite en
rem  parallele par open-boutique.bat.
rem ============================================================

rem Racine d'installation = dossier de ce script (se termine par \)
set "BOUTIQUE_HOME=%~dp0"

rem JRE et Tomcat embarques. On NEUTRALISE un JAVA_HOME systeme
rem eventuel (ex. vieux JDK 8) pour forcer l'usage du JRE embarque.
set "JAVA_HOME="
set "JRE_HOME=%BOUTIQUE_HOME%jre"
set "CATALINA_HOME=%BOUTIQUE_HOME%tomcat"
set "CATALINA_BASE=%BOUTIQUE_HOME%tomcat"

rem Emplacement de la base H2 : dans C:\Boutique\data (slashes pour JDBC).
rem Passe en VARIABLE D'ENVIRONNEMENT (lue par database.properties via
rem Spring) et non en -D : evite tout probleme de parsing du ';' par cmd.
set "BOUTIQUE_SLASH=%BOUTIQUE_HOME:\=/%"
set "BOUTIQUE_DB_URL=jdbc:h2:file:%BOUTIQUE_SLASH%data/boutique;DB_CLOSE_DELAY=-1"

if not exist "%BOUTIQUE_HOME%data" mkdir "%BOUTIQUE_HOME%data"

rem Si le serveur repond deja sur 8080, ne pas en demarrer un second.
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient).Connect('127.0.0.1',8080); exit 0 } catch { exit 1 }" >nul 2>&1
if %ERRORLEVEL%==0 goto :eof

rem Demarre Tomcat EN AVANT-PLAN de cette console masquee (pas de
rem nouvelle fenetre visible). L'arret se fait via stop-boutique.bat.
call "%CATALINA_HOME%\bin\catalina.bat" run
goto :eof
