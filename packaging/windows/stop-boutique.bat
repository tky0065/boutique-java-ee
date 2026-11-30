@echo off
setlocal
rem ============================================================
rem  Boutique - arret propre du serveur embarque
rem ============================================================
set "BOUTIQUE_HOME=%~dp0"
set "JAVA_HOME="
set "JRE_HOME=%BOUTIQUE_HOME%jre"
set "CATALINA_HOME=%BOUTIQUE_HOME%tomcat"
set "CATALINA_BASE=%BOUTIQUE_HOME%tomcat"

echo Arret du serveur Boutique...
call "%CATALINA_HOME%\bin\catalina.bat" stop 10 -force
echo Serveur arrete.
