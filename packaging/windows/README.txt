============================================================
 BOUTIQUE - Installation Windows (ZIP autonome)
============================================================

Ce paquet contient TOUT le necessaire pour faire fonctionner
l'application Boutique sur un PC Windows, SANS rien installer
d'autre : ni Java, ni Tomcat, ni base de donnees, ni Docker,
ni acces Internet.

Contenu du paquet :
  - install.bat        : installe l'application (une commande)
  - boutique-app.zip   : l'application + Tomcat + Java (embarques)
  - README.txt         : ce fichier

------------------------------------------------------------
 INSTALLATION
------------------------------------------------------------
1. Decompressez l'archive telechargee dans un dossier.
2. Double-cliquez sur "install.bat".
   (Windows demandera l'autorisation administrateur : acceptez.)
3. L'application est installee dans C:\Boutique et des
   raccourcis "Boutique" sont crees sur le Bureau et dans le
   menu Demarrer.
4. Repondez a la question "Demarrer avec Windows ?" selon
   votre preference.

Pour installer en activant d'emblee le demarrage automatique :
   install.bat /startup

------------------------------------------------------------
 UTILISATION
------------------------------------------------------------
- Lancer : double-cliquez sur le raccourci "Boutique" (Bureau
  ou menu Demarrer). Le serveur demarre EN ARRIERE-PLAN (aucune
  fenetre) et le navigateur s'ouvre automatiquement sur
  http://localhost:8080
- Arreter : executez  C:\Boutique\stop-boutique.bat
- Le serveur n'ecoute que sur l'ordinateur local (127.0.0.1) :
  il n'est pas accessible depuis le reseau.
- Les donnees sont stockees dans  C:\Boutique\data\boutique.mv.db
  (sauvegarde = copie de ce fichier).

------------------------------------------------------------
 SAUVEGARDES AUTOMATIQUES
------------------------------------------------------------
- L'application sauvegarde automatiquement la base (copie
  horodatee de boutique.mv.db) dans  C:\Boutique\backups :
    * chaque jour a minuit si le PC est allume ;
    * au 1er demarrage du jour s'il n'y a pas encore de
      sauvegarde du jour (robuste aux coupures a minuit) ;
    * a la fermeture de l'application.
- Les sauvegardes de plus de 30 jours sont purgees
  automatiquement.
- Copie sur cle USB / dossier (optionnel) : definir une fois
  la variable d'environnement systeme
    BOUTIQUE_BACKUP_EXTERNAL_DIR   (ex. E:\Sauvegardes-Boutique)
  Si le support est absent, la copie est ignoree et un
  avertissement s'affiche dans l'application (menu
  Administration > Sauvegardes).
- Copie cloud (optionnel) : BOUTIQUE_BACKUP_CLOUD_DIR
  (ex. un dossier OneDrive/Drive synchronise). Tentee
  uniquement quand Internet est disponible.

------------------------------------------------------------
 RESTAURATION EN UNE COMMANDE
------------------------------------------------------------
1. Fermez l'application (stop-boutique.bat) si elle tourne.
2. Double-cliquez sur  C:\Boutique\restore-boutique.bat
3. La liste numerotee des sauvegardes s'affiche ; tapez le
   numero de celle a restaurer, puis Entree.
4. La base courante est d'abord copiee (fichier
   *-pre-restore-*) par securite, puis remplacee par la
   sauvegarde choisie.
5. Relancez Boutique depuis le raccourci habituel.

Note : la base courante n'est jamais perdue lors d'une
restauration (une copie *-pre-restore-* est creee avant).
Si le disque local est perdu, restaurez depuis la copie USB
avec, en ligne de commande dans C:\Boutique :
   jre\bin\java -cp "tomcat\webapps\ROOT\WEB-INF\classes" ^
     com.enokdev.boutique.backup.BackupCli --dir "E:\Sauvegardes-Boutique" list
puis la meme commande avec "restore <numero>".

------------------------------------------------------------
 DESINSTALLATION
------------------------------------------------------------
Executez  C:\Boutique\uninstall.bat  (autorisation
administrateur demandee). Apres confirmation, le serveur est
arrete, la base de donnees est SAUVEGARDEE sur le Bureau
(dossier "Boutique-sauvegarde-<date>"), puis les raccourcis et
le dossier C:\Boutique sont supprimes.

------------------------------------------------------------
 TEST D'ACCEPTATION MANUEL (sur un Windows vierge)
------------------------------------------------------------
1. Copier l'archive sur une machine Windows 10/11 x64 sans
   Java ni Tomcat installes.
2. Decompresser, lancer install.bat, accepter l'elevation.
3. Verifier : dossier C:\Boutique cree, raccourcis presents.
4. Cliquer le raccourci Bureau : une fenetre peut apparaitre
   brievement, puis le navigateur s'ouvre sur
   http://localhost:8080 et la page de connexion s'affiche.
5. Verifier la persistance : creer une donnee, arreter
   (stop-boutique.bat), relancer : la donnee est conservee.
6. Si "demarrer avec Windows" a ete choisi : redemarrer la
   session et verifier que le serveur demarre seul.
7. Lancer uninstall.bat : le serveur s'arrete, C:\Boutique et
   les raccourcis disparaissent.

Aucun port ni serveur externe n'est requis : Tomcat ecoute en
local sur le port 8080.
