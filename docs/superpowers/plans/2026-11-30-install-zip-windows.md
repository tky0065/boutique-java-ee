# A2 — Installation en une commande (ZIP autonome Windows) — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Produire, via le build Maven, un ZIP Windows autonome (WAR + Tomcat 11 + JRE 21) dont `install.bat` installe l'appli dans `C:\Boutique` avec raccourcis et lanceur ouvrant http://localhost:8080.

**Architecture:** Les scripts Windows (`.bat`/`.vbs`) vivent dans `packaging/windows/`. Un profil Maven `windows-dist` télécharge Tomcat + JRE (cache + SHA-256), dépose le WAR en `tomcat/webapps/ROOT.war`, assemble la disposition `C:\Boutique`, et produit `boutique-app.zip` puis l'installeur `Boutique-Setup-Windows-<version>.zip`. L'appli, inchangée, est servie par Tomcat embarqué ; la base H2 est pointée via `BOUTIQUE_DB_URL`.

**Tech Stack:** Maven (`download-maven-plugin`, `maven-antrun-plugin`/Ant), Apache Tomcat 11.0.29, Eclipse Temurin JRE 21.0.13.1+2, cmd `.bat`, VBScript.

**Spec:** `docs/superpowers/specs/2026-11-30-install-zip-windows-design.md`

## Global Constraints

- Ne pas modifier : design system (JSP/CSS), entité `Produit`, config de persistance (`PersistenceConfig`, `database.properties`, `persistence.xml`). Packaging uniquement.
- Aucun gros binaire (JRE/Tomcat) committé : le build les télécharge.
- Chemin d'installation cible : `C:\Boutique`. App servie à la racine `http://localhost:8080/`.
- Tomcat **11.0.29** ; Temurin **JRE** (pas JDK) **21.0.13.1+2** Windows x64, SHA-256 `e15ee1e54a5a3b38027a09cedfa87bc3348d7dd3ce50866dd3d9671d7fffc6c1`.
- Profil `windows-dist` non actif par défaut : `./mvnw package` reste hors-ligne/rapide.

## Review Focus

- **Base H2 persistante entre démarrages** : le lanceur doit fixer `BOUTIQUE_DB_URL` vers un chemin absolu dans `C:\Boutique\data`, sinon la base se recrée ailleurs selon le CWD → vérifié par le test de boot (Task 4) qui relit une donnée écrite.
- **Chemins avec backslashes/espaces** : `C:\Boutique` et l'URL H2 doivent gérer `\`→`/` ; scripts entre guillemets → relecture scripts (Task 2/3).
- **Double lancement** : relancer le raccourci alors que le serveur tourne ne doit pas planter (Tomcat `start` idempotent / détection port) → documenté et géré dans `start-boutique.bat`.
- **Désinstallation auto-supprimante** : `uninstall.bat` doit pouvoir supprimer `C:\Boutique` y compris lui-même → délégation à une copie temporaire.
- **JSP compilées sans JDK** : Jasper doit utiliser l'`ecj.jar` de Tomcat sous JRE → prouvé par Task 4 (une page JSP rendue répond 200).

---

### Task 1: Scripts Windows (packaging/windows/)

**Files:**
- Create: `packaging/windows/install.bat`
- Create: `packaging/windows/start-boutique.bat`
- Create: `packaging/windows/Boutique.vbs`
- Create: `packaging/windows/stop-boutique.bat`
- Create: `packaging/windows/uninstall.bat`
- Create: `packaging/windows/README.txt`

**Interfaces:**
- Produces: disposition installée dans `C:\Boutique` avec `jre\`, `tomcat\`, lanceur `Boutique.vbs` → `start-boutique.bat`. `install.bat` attend, à côté de lui, un `boutique-app.zip` (payload) et le décompresse dans `C:\Boutique`.

- [ ] **Step 1 — `start-boutique.bat`** : dérive `BOUTIQUE_HOME=%~dp0`, pose `CATALINA_HOME`/`CATALINA_BASE=%BOUTIQUE_HOME%tomcat`, `JRE_HOME=%BOUTIQUE_HOME%jre`, `CATALINA_OPTS=-DBOUTIQUE_DB_URL=jdbc:h2:file:<home slashes>data/boutique;DB_CLOSE_DELAY=-1` (remplacer `\`→`/`), appelle `catalina.bat start`, attend que 8080 réponde (boucle PowerShell `Test-NetConnection`/`Invoke-WebRequest`, timeout ~60 s), puis `start "" http://localhost:8080`.
- [ ] **Step 2 — `Boutique.vbs`** : `WScript.Shell.Run "...start-boutique.bat", 0, False` (fenêtre masquée), chemin dérivé du dossier du script.
- [ ] **Step 3 — `stop-boutique.bat`** : mêmes `CATALINA_HOME`/`JRE_HOME`, `catalina.bat stop 10 -force`.
- [ ] **Step 4 — `install.bat`** : vérifie droits/chemin, crée `C:\Boutique`, `powershell -NoProfile -Command "Expand-Archive -Force '%~dp0boutique-app.zip' 'C:\Boutique'"`, crée raccourcis Bureau + Menu Démarrer vers `C:\Boutique\Boutique.vbs` (via `WScript.Shell.CreateShortcut` en PowerShell), gère l'option « démarrer avec Windows » : argument `/startup` ou invite `choice` (défaut non) → raccourci dans `shell:startup`. Message final indiquant le raccourci.
- [ ] **Step 5 — `uninstall.bat`** : appelle `stop-boutique.bat`, supprime les 3 raccourcis (Bureau, Menu Démarrer, Démarrage), puis se copie dans `%TEMP%` et relance cette copie qui `rmdir /s /q C:\Boutique`.
- [ ] **Step 6 — `README.txt`** : instructions d'installation, démarrage, arrêt, désinstallation, et procédure de test manuel Windows.
- [ ] **Step 7 — Vérification** : relire chaque script ; équilibrage guillemets/`%var%`, pas de CRLF manquant (fichiers en CRLF pour Windows). Pas d'exécution possible sur macOS — noté.

### Task 2: Profil Maven `windows-dist` (téléchargement + assemblage)

**Files:**
- Modify: `pom.xml` (ajout d'un `<profiles>` avec le profil `windows-dist`)
- Create: `packaging/windows/build.xml` *(optionnel si antrun inline suffit ; sinon script Ant externalisé)*

**Interfaces:**
- Consumes: le WAR `target/boutique-<version>.war` (packaging existant), les scripts de Task 1.
- Produces: `target/dist/Boutique-Setup-Windows-<version>.zip`.

- [ ] **Step 1** : ajouter `download-maven-plugin` (phase `prepare-package`) : télécharger Tomcat 11.0.29 ZIP (archive.apache.org) et Temurin JRE ZIP, `unpack=true`, vérifier SHA-256, cache dans `${settings.localRepository}/.cache/download-maven-plugin` (défaut du plugin).
- [ ] **Step 2** : `maven-antrun-plugin` (phase `package`, après le WAR) : construire `target/dist/boutique/` → copier l'arbo Tomcat décompressée dans `tomcat/`, le JRE dans `jre/`, le WAR en `tomcat/webapps/ROOT.war`, les scripts (`Boutique.vbs`, `start-boutique.bat`, `stop-boutique.bat`, `uninstall.bat`, `README.txt`) à la racine. Supprimer `tomcat/webapps/{ROOT,docs,examples,manager,host-manager}` d'origine pour éviter les conflits.
- [ ] **Step 3** : zipper `target/dist/boutique/` → `target/dist/boutique-app.zip` ; puis zipper (`install.bat` + `boutique-app.zip` + `README.txt`) → `target/dist/Boutique-Setup-Windows-${project.version}.zip`.
- [ ] **Step 4 — Vérification** : `./mvnw -Pwindows-dist -DskipTests package` ; attendu : `Boutique-Setup-Windows-*.zip` créé. Inspecter : `unzip -l` montre `install.bat`, `boutique-app.zip` ; dans le payload : `jre/bin/java.exe`, `tomcat/bin/catalina.bat`, `tomcat/webapps/ROOT.war`, scripts racine.

### Task 3: README racine du dépôt / doc d'utilisation

**Files:**
- Modify: `docs/` (ajout d'une note de packaging) ou `packaging/windows/README.txt` déjà couvert — consigner la commande de build et le test manuel.

- [ ] **Step 1** : documenter dans le README du packaging la commande `./mvnw -Pwindows-dist package` et le chemin du ZIP produit.
- [ ] **Step 2 — Vérification** : relecture.

### Task 4: Preuve d'exécution du cœur applicatif (hors Windows)

**Files:** aucun (vérification runtime)

- [ ] **Step 1** : télécharger Tomcat 11.0.29 (déjà en cache du build), déposer `ROOT.war`, régler `BOUTIQUE_DB_URL=jdbc:h2:file:<tmp>/data/boutique;DB_CLOSE_DELAY=-1`, démarrer `catalina.sh run` avec la JVM 21 locale.
- [ ] **Step 2** : `curl -sS -o /dev/null -w "%{http_code}" http://localhost:8080/` → attendu `200` ou `302` (page login). Vérifier qu'une JSP est rendue (pas d'erreur Jasper) et que `data/boutique.mv.db` est créé.
- [ ] **Step 3** : arrêter Tomcat. Consigner le résultat réel comme preuve que WAR + Tomcat 11 + H2 fonctionnent ensemble.
