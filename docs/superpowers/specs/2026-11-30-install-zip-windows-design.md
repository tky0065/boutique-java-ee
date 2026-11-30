# Design — A2 : Installation en une commande (ZIP autonome Windows)

- Issue : [#9](https://github.com/tky0065/boutique-java-ee/issues/9)
- Statut : Approuvé (corps de l'issue = spécification validée, dispatch `/gii-frontier`)
- Date : 2026-11-30

## Intention et pourquoi

Permettre d'installer l'application sur un **PC Windows mono-poste en une seule
commande**, sans aucun pré-requis (ni Java, ni Tomcat, ni Docker, ni accès
réseau). Le gérant de la boutique télécharge un ZIP, lance `install.bat`, et
dispose d'un raccourci qui démarre l'application et ouvre le navigateur.

Cette tâche s'appuie sur la migration H2 fichier embarquée (issue #2, déjà sur
`master`) : l'application est déjà 100 % hors-ligne, un seul fichier de base.

## Objectifs

- Paquet **ZIP autonome** : application (WAR) + **Tomcat embarqué** + **JRE 21
  embarqué**. Aucune dépendance externe.
- `install.bat` : décompresse dans `C:\Boutique`, crée un **raccourci bureau +
  menu Démarrer**, et un lanceur qui démarre le serveur puis **ouvre le
  navigateur sur http://localhost:8080**.
- Option « démarrer avec Windows ».
- Script d'arrêt et script de désinstallation propre.

## Non-objectifs / anti-objectifs

- Ne PAS toucher au design system (JSP/CSS), à l'entité `Produit`, ni à la
  configuration de persistance — d'autres issues en sont propriétaires.
- Ne PAS committer de gros binaires (JRE/Tomcat) dans Git : le build les
  télécharge et assemble le ZIP.
- Pas de service Windows (`sc.exe`) : hors périmètre ; l'option « démarrer avec
  Windows » utilise le dossier Démarrage de l'utilisateur.
- Pas de support multi-poste / multi-utilisateur concurrent (H2 mono-instance).

## Contraintes

- Application : Spring WebMVC, **WAR** avec **JSP** (nécessite un conteneur
  servlet avec Jasper), Jakarta Servlet 6.1 / JSP 4.0, Java 21.
- Base H2 fichier : URL par défaut `jdbc:h2:file:./data/boutique` (relative au
  répertoire de travail JVM), surchargeable par `BOUTIQUE_DB_URL`.
- Le build de packaging tourne sur n'importe quel OS (ici macOS) ; les scripts
  cibles sont Windows (`.bat`/`.vbs`). L'assemblage ne doit donc rien exiger de
  spécifique à Windows.

## Décisions de mise en œuvre (choix de l'implémenteur)

1. **Conteneur** : **Apache Tomcat 11.0.29** (Jakarta EE 11 : Servlet 6.1 /
   JSP 4.0, cohérent avec le POM). La distribution ZIP standard de Tomcat est
   embarquée ; le WAR est déposé en `tomcat/webapps/ROOT.war` → application
   servie à la racine `http://localhost:8080/`. Jasper compile les JSP avec
   l'`ecj.jar` fourni par Tomcat : un **JRE** (pas un JDK complet) suffit.
2. **JVM** : **Eclipse Temurin JRE 21** (Windows x64, `jdk-21.0.13.1+2`),
   embarqué dans `C:\Boutique\jre`. Vérification SHA-256 au téléchargement.
3. **Chemin de la base** : le lanceur fixe
   `BOUTIQUE_DB_URL=jdbc:h2:file:<C:/Boutique>/data/boutique;DB_CLOSE_DELAY=-1`
   (chemin dérivé de l'emplacement d'installation, backslashes → slashes) via
   `CATALINA_OPTS`, pour que la base vive toujours dans `C:\Boutique\data`
   indépendamment du répertoire de travail.
4. **Disposition installée** (`C:\Boutique`) :
   ```
   C:\Boutique\
     jre\                     JRE Temurin 21
     tomcat\                  Apache Tomcat 11 (webapps\ROOT.war = l'appli)
     data\                    base H2 (créée au 1er démarrage)
     Boutique.vbs             lanceur silencieux (démarre le serveur + navigateur)
     start-boutique.bat       logique de démarrage (env, Tomcat, attente, navigateur)
     stop-boutique.bat        arrêt propre du serveur
     uninstall.bat            désinstallation (arrêt + suppression raccourcis + dossier)
     README.txt
   ```
5. **Lanceur** : `Boutique.vbs` lance `start-boutique.bat` sans fenêtre console
   visible. `start-boutique.bat` positionne `JRE_HOME`, `CATALINA_HOME`,
   `CATALINA_OPTS`, démarre Tomcat (`catalina.bat start`), attend que le port
   8080 réponde, puis ouvre le navigateur par défaut sur http://localhost:8080.
6. **Paquet livré** : le build produit `Boutique-Setup-Windows-<version>.zip`
   contenant `install.bat`, le payload `boutique-app.zip` (toute la disposition
   ci-dessus) et `README.txt`. `install.bat` **décompresse** `boutique-app.zip`
   dans `C:\Boutique` (PowerShell `Expand-Archive`), puis crée les raccourcis
   bureau + menu Démarrer vers `Boutique.vbs`, et propose l'option « démarrer
   avec Windows » (raccourci dans le dossier Démarrage de l'utilisateur ;
   activable aussi sans invite via `install.bat /startup`).
7. **Assemblage par le build (Maven, profil `windows-dist`)** :
   - `download-maven-plugin` télécharge (avec cache + vérification SHA-256) les
     ZIP Tomcat et JRE et les décompresse.
   - `maven-antrun-plugin` met en place la disposition, copie le WAR en
     `ROOT.war`, copie les scripts `packaging/windows/`, crée `boutique-app.zip`
     puis `Boutique-Setup-Windows-<version>.zip`.
   - Profil non actif par défaut : `./mvnw package` reste rapide et hors-ligne ;
     `./mvnw -Pwindows-dist package` produit le ZIP d'installation.

## Critères d'acceptation

- Sur un Windows vierge, `install.bat` suffit pour avoir l'appli opérationnelle
  via un raccourci (bureau ou menu Démarrer).
- Aucun port/serveur externe requis ; tout est embarqué.

## Vérification possible hors Windows (macOS, CI non-Windows)

- `./mvnw -Pwindows-dist package` produit réellement le ZIP d'installation avec
  la bonne arborescence (JRE + Tomcat + `ROOT.war` + scripts).
- **Preuve du cœur applicatif** : déployer le même `ROOT.war` dans Tomcat 11
  avec une JVM 21 et `BOUTIQUE_DB_URL` pointant un dossier temporaire, démarrer,
  et vérifier que http://localhost:8080 répond (l'appli boote et sert avec H2).
- Vérification syntaxique/structurelle des scripts `.bat`/`.vbs`.

## Ce qui reste au test manuel Windows

- Exécution réelle de `install.bat` sur un Windows vierge, création des
  raccourcis, lanceur silencieux, option « démarrer avec Windows », arrêt et
  désinstallation. Procédure documentée dans `README.txt` et la section manuelle.
