' ============================================================
'  Boutique - lanceur silencieux
'  Demarre le serveur sans fenetre console visible.
' ============================================================
Set shell = CreateObject("WScript.Shell")
Set fso = CreateObject("Scripting.FileSystemObject")
scriptDir = fso.GetParentFolderName(WScript.ScriptFullName)
' 0 = fenetre masquee ; False = ne pas attendre la fin
shell.Run """" & scriptDir & "\start-boutique.bat""", 0, False
