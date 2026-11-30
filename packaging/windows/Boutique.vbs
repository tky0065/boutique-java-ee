' ============================================================
'  Boutique - lanceur silencieux
'  Demarre le serveur SANS aucune fenetre visible, puis ouvre
'  le navigateur sur l'application une fois le serveur pret.
' ============================================================
Set shell = CreateObject("WScript.Shell")
Set fso = CreateObject("Scripting.FileSystemObject")
dir = fso.GetParentFolderName(WScript.ScriptFullName)
' 0 = fenetre masquee ; False = ne pas attendre la fin
shell.Run """" & dir & "\start-boutique.bat""", 0, False
shell.Run """" & dir & "\open-boutique.bat""", 0, False
