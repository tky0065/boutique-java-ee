@echo off
setlocal
rem ============================================================
rem  Boutique - ouverture du navigateur une fois le serveur pret
rem  Execute en parallele (fenetre masquee) par Boutique.vbs.
rem ============================================================
set /a TRIES=0
:wait
set /a TRIES+=1
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient).Connect('127.0.0.1',8080); exit 0 } catch { exit 1 }" >nul 2>&1
if %ERRORLEVEL%==0 goto open
if %TRIES% GEQ 90 goto open
powershell -NoProfile -Command "Start-Sleep -Seconds 1" >nul 2>&1
goto wait
:open
start "" "http://localhost:8080"
