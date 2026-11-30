# A3 — Sauvegarde automatique & restauration — Plan d'implémentation

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (sole
> implementer, tasks share the `BackupEngine`/`BackupPaths` core). Steps use
> checkbox (`- [ ]`) syntax.

**Goal:** Sauvegardes quotidiennes robustes du fichier H2 `boutique.mv.db` (triple
déclencheur, rétention 30 j, copie externe/cloud) et restauration en une commande.

**Architecture:** Un cœur pur sans Spring (`BackupPaths` + `BackupEngine`) testé
sur répertoire temporaire ; un `BackupService` Spring qui l'orchestre via
scheduling + cycle de vie ; une CLI `BackupCli` + un `restore-boutique.bat` pour
la restauration appli arrêtée ; une page admin in-app pour la liste + les
avertissements.

**Tech Stack:** Java 21, Spring WebMVC 6.2 (`@Scheduled`, `@EnableScheduling`,
`@EventListener`), JUnit 5, H2 fichier, JSP + design system existant.

**Spec:** `docs/superpowers/specs/2026-11-30-sauvegarde-restauration-design.md`

## Global Constraints

- Chemin de la base **dérivé** de `db.url` (`BOUTIQUE_DB_URL`) — jamais codé en dur.
- Ne pas modifier le design system (#3) ni les entités JPA.
- Ne pas refaire l'installeur #9 ; se greffer sur `packaging/windows/` + profil
  `windows-dist`.
- Tests sur **répertoire temporaire uniquement**, jamais les vraies données.
- Rétention par défaut **30 jours**. Horodatage `yyyyMMdd-HHmmss`.
- `Clock` injecté dans le moteur pour un test déterministe.

## Review Focus

- **URL `mem:` ou sans `file:`** → `BackupPaths` doit signaler « pas de fichier »
  (no-op), pas planter. (Task 1)
- **Dossier backups inexistant au 1er lancement** → `performBackup` le crée. (Task 2)
- **Base absente** (1er démarrage, aucune donnée encore) → `performBackup` ne
  plante pas, log + skip. (Task 2 / Task 3)
- **Restauration avec index invalide** → message clair, aucune écriture. (Task 4)
- **Dossier externe configuré mais absent** → sauvegarde locale réussit quand
  même, avertissement mémorisé. (Task 3)

---

### Task 1: `BackupPaths` — dérivation des chemins

**Files:**
- Create: `src/main/java/com/enokdev/boutique/backup/BackupPaths.java`
- Test: `src/test/java/com/enokdev/boutique/backup/BackupPathsTest.java`

**Interfaces:**
- Produces: `BackupPaths.fromJdbcUrl(String jdbcUrl, String backupDirOverride)` →
  `Optional<BackupPaths>` (empty si pas de base fichier) ; instance expose
  `Path dbFile()`, `Path backupDir()`, `String baseName()` (= `boutique`).

- [ ] **Step 1:** Write failing tests `BackupPathsTest`:
  `fromJdbcUrl("jdbc:h2:file:./data/boutique;DB_CLOSE_DELAY=-1", null)` →
  `dbFile` finit par `data/boutique.mv.db`, `backupDir` finit par `backups`,
  `baseName()=="boutique"` ; `fromJdbcUrl("jdbc:h2:mem:test", null)` →
  `Optional.empty()` ; override `backupDirOverride="/tmp/x"` → `backupDir` =
  `/tmp/x`.
- [ ] **Step 2:** Run `sh ./mvnw -q -Dtest=BackupPathsTest test` → FAIL (classe absente).
- [ ] **Step 3:** Implement `BackupPaths` : parse préfixe `jdbc:h2:file:` → fin au
  premier `;`, normaliser (`./`), `dbFile = <chemin>.mv.db`,
  `backupDir = override != null/blank ? override : dbFile.getParent().getParent().resolve("backups")`
  (fallback `dbFile.getParent().resolve("backups")` si pas de grand-parent).
  Retour `empty` si l'URL ne contient pas `:file:`.
- [ ] **Step 4:** Run tests → PASS.
- [ ] **Step 5:** Commit `feat(backup): dérivation des chemins de sauvegarde`.

### Task 2: `BackupEngine` — moteur pur (copie, rétention, liste, restore)

**Files:**
- Create: `src/main/java/com/enokdev/boutique/backup/BackupEngine.java`
- Create: `src/main/java/com/enokdev/boutique/backup/BackupInfo.java` (record :
  `String fileName, Instant createdAt, long sizeBytes, LocalDate date`)
- Test: `src/test/java/com/enokdev/boutique/backup/BackupEngineTest.java`

**Interfaces:**
- Consumes: `BackupPaths`.
- Produces: `new BackupEngine(Path dbFile, Path backupDir, int retentionDays, Clock clock)` ;
  `Optional<BackupInfo> performBackup()` ; `boolean shouldBackupToday()` ;
  `List<BackupInfo> listBackups()` ; `int purge()` ;
  `boolean dbChangedSinceLastBackup()` ;
  `void restore(String fileNameOrNull, int indexOrNeg)` (résolution index 1-based
  sur `listBackups()`), lève `IllegalArgumentException` si cible introuvable.
  Nom de sauvegarde : `boutique-yyyyMMdd-HHmmss.mv.db`.

- [ ] **Step 1:** Write failing `BackupEngineTest` (tout sur `@TempDir`, `Clock.fixed`):
  - `performBackup` crée un fichier `boutique-<horodate>.mv.db` de même contenu ;
    crée `backupDir` s'il manque.
  - base absente → `performBackup` renvoie `Optional.empty()` sans exception.
  - `shouldBackupToday` : aucune sauvegarde → `true` ; après `performBackup` (même
    `Clock`) → `false`.
  - `purge` : un fichier daté de 40 j (nom horodaté passé) est supprimé,
    un de 10 j conservé (rétention 30).
  - `listBackups` : tri plus récent d'abord.
  - `restore(null, 1)` écrase la base par la sauvegarde choisie et crée une copie
    `boutique-pre-restore-*.mv.db` ; `restore(null, 99)` lève `IllegalArgumentException`.
  - `dbChangedSinceLastBackup` : vrai si base modifiée (taille/mtime) depuis la
    dernière sauvegarde, faux juste après `performBackup`.
- [ ] **Step 2:** Run `sh ./mvnw -q -Dtest=BackupEngineTest test` → FAIL.
- [ ] **Step 3:** Implement `BackupEngine` : `Files.copy` vers temp dans `backupDir`
  puis `Files.move` (ATOMIC si possible) ; parse date depuis le nom pour
  `listBackups`/`purge` ; `restore` copie d'abord la base courante en
  `boutique-pre-restore-<horodate>.mv.db` (si base présente) puis copie la cible
  sur `dbFile`. Ignorer les fichiers ne correspondant pas au motif.
- [ ] **Step 4:** Run tests → PASS.
- [ ] **Step 5:** Commit `feat(backup): moteur copie/rétention/restore testé`.

### Task 3: `BackupService` Spring — triple déclencheur + externe/cloud + avert.

**Files:**
- Create: `src/main/java/com/enokdev/boutique/backup/BackupService.java`
- Create: `src/main/java/com/enokdev/boutique/backup/ConnectivityCheck.java`
  (interface `boolean isOnline()` + impl TCP courte ; défaut bean)
- Create: `src/main/java/com/enokdev/boutique/config/BackupConfig.java`
  (`@Configuration @EnableScheduling @PropertySource({"classpath:database.properties","classpath:backup.properties"})`)
- Create: `src/main/resources/backup.properties`
- Modify: `src/main/java/com/enokdev/boutique/config/WebConfig.java` (rien si le
  `@ComponentScan` couvre déjà `com.enokdev.boutique.backup` — vérifier ; sinon
  rien car scan = base package)
- Test: `src/test/java/com/enokdev/boutique/backup/BackupServiceTest.java`

**Interfaces:**
- Consumes: `BackupPaths`, `BackupEngine`, `ConnectivityCheck`, `Environment`.
- Produces: `performBackupNow()` (page admin) ; `List<BackupInfo> listBackups()` ;
  `Optional<String> externalWarning()` ; `@Scheduled` `scheduledMidnightBackup()` ;
  `@EventListener(ContextRefreshedEvent)` `catchUpOnStartup()` ; `@PreDestroy`
  `backupOnShutdown()`. Logique externe/cloud dans `afterBackup(BackupInfo)`.

- [ ] **Step 1:** Write failing `BackupServiceTest` (construction directe, pas de
  contexte Spring ; `@TempDir` ; `ConnectivityCheck` stub) :
  - externe configuré **présent** → la sauvegarde est copiée dans le dossier
    externe ; `externalWarning()` vide.
  - externe configuré **absent** → sauvegarde locale OK, `externalWarning()`
    présent (non vide).
  - cloud configuré + `isOnline()==false` → pas de copie cloud ; + `true` → copie.
  - `catchUpOnStartup` appelle `performBackup` seulement si `shouldBackupToday()`.
  Pour tester sans Spring, exposer un constructeur prenant
  `(BackupEngine, externalDir, cloudDir, ConnectivityCheck)`.
- [ ] **Step 2:** Run `sh ./mvnw -q -Dtest=BackupServiceTest test` → FAIL.
- [ ] **Step 3:** Implement `BackupService` : constructeur Spring lit
  `env.getProperty("db.url")` + `backup.*`, construit `BackupPaths`/`BackupEngine`
  (si `Optional.empty` → service inactif, log) ; `afterBackup` copie vers externe
  (si présent, sinon mémorise warning) et vers cloud (si online). `@Scheduled(cron
  = "0 0 0 * * *")` → `performBackup`. `@EventListener(ContextRefreshedEvent)` →
  `if (shouldBackupToday) performBackup`. `@PreDestroy` → `if
  (dbChangedSinceLastBackup) performBackup`. `backup.properties` avec les 5 clés.
- [ ] **Step 4:** Run tests → PASS ; puis `sh ./mvnw -q -DskipTests package` pour
  valider le câblage/compilation.
- [ ] **Step 5:** Commit `feat(backup): service Spring triple déclencheur + externe/cloud`.

### Task 4: `BackupCli` + `restore-boutique.bat`

**Files:**
- Create: `src/main/java/com/enokdev/boutique/backup/BackupCli.java` (`main`)
- Create: `packaging/windows/restore-boutique.bat`
- Modify: `pom.xml` (profil `windows-dist` : ajouter `restore-boutique.bat` au
  fileset copié dans l'app)
- Modify: `packaging/windows/README.txt` (section restauration)
- Test: `src/test/java/com/enokdev/boutique/backup/BackupCliTest.java`

**Interfaces:**
- Consumes: `BackupPaths`, `BackupEngine`.
- Produces: `BackupCli.run(String[] args, Map<String,String> env, PrintStream out)`
  → `int` (code retour) ; `main` délègue en lisant `System.getenv`. Commandes :
  `list`, `restore <index>`, `restore --file <nom>`, `backup`.

- [ ] **Step 1:** Write failing `BackupCliTest` : `run(["list"], env, out)` avec
  `BOUTIQUE_DB_URL` + `BOUTIQUE_BACKUP_DIR` pointant un `@TempDir` contenant 2
  sauvegardes → sortie liste les 2, code 0 ; `run(["restore","1"], ...)` restaure
  et renvoie 0 ; `run(["restore","99"], ...)` → code != 0, message d'erreur ;
  `run([], ...)` affiche l'usage, code != 0.
- [ ] **Step 2:** Run `sh ./mvnw -q -Dtest=BackupCliTest test` → FAIL.
- [ ] **Step 3:** Implement `BackupCli` (pur JDK) : construit `BackupPaths` depuis
  `env` (`BOUTIQUE_DB_URL` défaut = celui de `database.properties`,
  `BOUTIQUE_BACKUP_DIR`), rétention `BOUTIQUE_BACKUP_RETENTION_DAYS` (30), `Clock
  .systemDefaultZone()`. Puis `restore-boutique.bat` : neutralise `JAVA_HOME`,
  `JRE_HOME=%~dp0jre`, `BOUTIQUE_DB_URL` comme `start-boutique.bat`, `stop`
  serveur, exécute la classe via le JRE embarqué contre `tomcat\webapps\ROOT\WEB-INF\classes`
  (extrait de `ROOT.war` si absent), `list` puis invite d'index puis `restore`,
  `pause`. Ajouter au profil `windows-dist` + README.
- [ ] **Step 4:** Run tests → PASS.
- [ ] **Step 5:** Commit `feat(backup): CLI de restauration en une commande + script Windows`.

### Task 5: Page admin in-app (liste + avertissement + sauvegarde manuelle)

**Files:**
- Create: `src/main/java/com/enokdev/boutique/controller/SauvegardeController.java`
- Create: `src/main/webapp/views/sauvegardes/sauvegardes.jsp`
- Modify: `src/main/webapp/views/layout/sidebar.jsp` (lien ADMIN)
- Modify: `.gitignore` (`/backups/`)

**Interfaces:**
- Consumes: `BackupService.listBackups()`, `externalWarning()`, `performBackupNow()`.
- Produces: `GET /sauvegardes` (liste + warning), `POST /sauvegardes/executer`
  (flash succès → redirect). `@RequiredRole(Utilisateur.Role.ADMIN)`.

- [ ] **Step 1:** Implement `SauvegardeController` (modèle `backups`, `warning`,
  rappel procédure restore), JSP dans le design system (réutilise
  `sidebar/header/messages`), lien sidebar ADMIN, `.gitignore`.
- [ ] **Step 2:** Run `sh ./mvnw -q -DskipTests package` → BUILD SUCCESS (JSP
  compile au déploiement, mais le WAR doit s'assembler).
- [ ] **Step 3:** Commit `feat(backup): page admin liste des sauvegardes + avertissement`.

### Task 6: Vérification finale + revue

- [ ] **Step 1:** `sh ./mvnw clean package` → BUILD SUCCESS, tous tests verts.
- [ ] **Step 2:** Revue indépendante (modèle sonnet) via `requesting-code-review`.
- [ ] **Step 3:** Corriger constats critiques/importants, re-vérifier.
- [ ] **Step 4:** Push branche, clore l'issue selon `delivery.md`.
