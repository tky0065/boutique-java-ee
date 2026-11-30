# A3 — Sauvegarde automatique & restauration en une commande (issue #10)

> Document de conception. Le corps de l'issue #10 fait foi comme spécification
> approuvée ; ce document fige les décisions de conception et les choix laissés
> à l'implémenteur, pour un poste unique (mono-poste), hors-ligne, Windows.

## Intention et pourquoi

La boutique tourne sur un **unique PC** (mono-poste), souvent dans un contexte
de **coupures de courant (délestages)**. Toute la base est un seul fichier H2
`boutique.mv.db`. Une perte de ce fichier = perte totale des données. On veut
donc des **sauvegardes quotidiennes robustes** (même si le PC est éteint à
minuit) et une **restauration simple, en une commande**, sans compétence
technique de la part du commerçant.

## Objectifs

1. Au moins **une sauvegarde par jour d'utilisation**, garantie même si le PC
   est éteint à minuit.
2. Sauvegarde = **copie horodatée** de `boutique.mv.db` dans `backups/`.
3. **Rétention 30 jours** avec purge automatique au-delà.
4. **Copie externe** (dossier/USB) configurable une fois, ignorée en silence si
   absente mais **signalée dans l'appli**.
5. **Copie cloud optionnelle** quand Internet est disponible.
6. **Restauration en une commande** : liste les sauvegardes et restaure celle
   choisie, en remettant la base dans l'état de cette sauvegarde.

## Non-objectifs / anti-objectifs

- Pas de sauvegarde **continue**/incrémentale ni de réplication temps réel.
- Pas de **restauration à chaud** depuis l'appli pendant que la base est ouverte
  (voir « Restauration », risque de corruption / fichier verrouillé).
- Pas d'intégration d'un **SDK cloud propriétaire** (Google Drive, S3…) : hors
  périmètre pour une appli hors-ligne mono-poste. La « copie cloud » se fait
  vers un **dossier cible configurable** (typiquement un dossier synchronisé
  OneDrive/Drive), tentée seulement quand la connectivité est détectée.
- Pas de modification du **design system** (#3) ni des **entités** JPA.
- Ne pas refaire l'installeur Windows (#9) ; seulement s'y **greffer**.

## Contraintes

- Spring WebMVC 6.2 (pas Spring Boot), Java 21, WAR sur Tomcat 11, H2 fichier.
- Le chemin de la base vient de la config **externalisée** (#2) :
  `BOUTIQUE_DB_URL` / `database.properties`. Le fichier `.mv.db` en est dérivé,
  **jamais codé en dur**.
- Disposition d'installation Windows (#9) : `C:\Boutique\` contient `tomcat\`,
  `jre\`, `data\boutique.mv.db`, les scripts `*.bat`. Les sauvegardes et les
  scripts de restauration doivent s'inscrire dans cette disposition.

## Conception retenue

### Dérivation des chemins (`BackupPaths`)

Classe pure, sans Spring. Entrée : l'URL JDBC H2 (ex.
`jdbc:h2:file:C:/Boutique/data/boutique;DB_CLOSE_DELAY=-1`) + surcharges
optionnelles. Elle extrait le préfixe `file:` jusqu'au premier `;`, retire un
éventuel `./`, et produit :
- **fichier base** : `<chemin>.mv.db` ;
- **dossier sauvegardes** : par défaut `<parent-du-.mv.db>/../backups`
  (c.-à-d. `C:\Boutique\backups`, frère de `data\`), surchargé par
  `BOUTIQUE_BACKUP_DIR`.

Gère les URLs `mem:` (base en mémoire) en signalant qu'il n'y a pas de fichier à
sauvegarder (CLI/lancement : no-op au lieu d'échouer).

### Moteur (`BackupEngine`) — logique pure, testable

Construit avec : fichier base, dossier backups, rétention (jours), `Clock`.
Aucune dépendance Spring. Responsabilités :
- `nomHorodate(instant)` → `boutique-yyyyMMdd-HHmmss.mv.db`.
- `shouldBackupToday()` → vrai s'il n'existe **aucune** sauvegarde datée
  d'aujourd'hui (décision déterministe, cœur des critères d'acceptation).
- `performBackup()` → copie atomique (`Files.copy` vers fichier temp puis
  `ATOMIC_MOVE`/`move`) de la base vers `backups/`, puis purge.
- `listBackups()` → liste triée (plus récent d'abord) : nom, instant, taille.
- `purge()` → supprime les sauvegardes dont la date < aujourd'hui − rétention.
- `restore(cible)` → **copie de sécurité** de la base courante
  (`boutique-pre-restore-<horodate>.mv.db`) puis écrase le `.mv.db` par la
  sauvegarde choisie. Refuse si la cible n'existe pas.

Le moteur ne connaît ni le réseau ni Spring : il se teste intégralement sur un
répertoire temporaire, sans jamais toucher aux vraies données.

### Déclenchement triple (`BackupService`, Spring `@Service`)

Un seul service orchestre les trois déclencheurs, tous convergeant vers
`BackupEngine`. Construit à partir de l'`Environment` (lit `db.url` comme
`PersistenceConfig`, + propriétés `backup.*`). Scheduling activé via
`@EnableScheduling`.

| Déclencheur | Mécanisme | Politique |
|---|---|---|
| (a) **00h00 si PC allumé** | `@Scheduled(cron="0 0 0 * * *")` | `performBackup()` inconditionnel (snapshot de minuit) |
| (b) **à la fermeture** | `@PreDestroy` (fermeture du contexte au stop/undeploy Tomcat) | `performBackup()` si la base a changé depuis la dernière sauvegarde (évite un doublon identique) |
| (c) **1er démarrage du jour** | `@EventListener(ContextRefreshedEvent)` au démarrage | `performBackup()` **si** `shouldBackupToday()` |

La **robustesse au PC éteint à minuit** est assurée par (c) : si (a) n'a pas pu
s'exécuter, le premier lancement du jour rattrape. (b) ajoute un filet de
sécurité capturant l'état de fin de session. La rétention 30 j absorbe les
éventuels doublons (a)+(b)+(c) le même jour.

### Copie externe (USB/dossier) + avertissement in-app

`BOUTIQUE_BACKUP_EXTERNAL_DIR` (configuré une fois). Après chaque
`performBackup()`, si défini : si le dossier existe → copier la sauvegarde
dedans ; s'il est **absent** → **ignorer en silence** côté sauvegarde mais
**mémoriser un avertissement** exposé dans l'appli (page admin). Si non
configuré → rien.

### Copie cloud optionnelle

`BOUTIQUE_BACKUP_CLOUD_DIR` + sonde de connectivité injectable
(`ConnectivityCheck`, par défaut tentative TCP courte vers un hôte public,
timeout bref). Copie tentée uniquement si configuré **et** en ligne ; sinon
ignorée silencieusement (log). Pas de SDK cloud (cf. anti-objectifs).

### Restauration « en une commande »

**Choix : CLI Java `BackupCli` (moteur partagé) + enrobage Windows
`restore-boutique.bat`.** Justification mono-poste/hors-ligne :

- Restaurer un fichier H2 **pendant que l'appli le tient ouvert** verrouille le
  fichier et laisse des caches Hibernate incohérents → risque de corruption. La
  restauration **sûre** se fait **appli arrêtée**. Une action in-app qui
  « restaure à chaud » est donc écartée.
- `BackupCli` (pur JDK, aucune dépendance → tourne avec le seul JRE embarqué,
  sans Tomcat) : `list` affiche les sauvegardes numérotées ; `restore [n|nom]`
  fait la copie de sécurité puis restaure. Lit la même config que l'appli
  (`BOUTIQUE_DB_URL`, `BOUTIQUE_BACKUP_DIR`).
- `restore-boutique.bat` (disposition #9) : la **vraie** « une commande » pour le
  commerçant — arrête le serveur, fixe `BOUTIQUE_DB_URL` comme
  `start-boutique.bat`, lance `BackupCli` via le JRE embarqué, puis invite à
  relancer. Ajouté au profil `windows-dist` et au dossier `packaging/windows/`.

La **page admin in-app** (voir ci-dessous) **liste** les sauvegardes et explique
la procédure de restauration, mais ne restaure pas à chaud.

### Surface in-app (page admin)

`SauvegardeController` (`/sauvegardes`, `@RequiredRole(ADMIN)`), JSP réutilisant
le layout/design system existant + ajout d'un lien sidebar (ADMIN). Contenu :
- liste des sauvegardes (date, taille) ;
- **avertissement** si le dossier externe est configuré mais absent ;
- bouton « Sauvegarder maintenant » (POST → `performBackup()`), flash de succès ;
- rappel de la procédure de restauration en une commande.

Satisfait l'exigence « avertissement dans l'appli » sans restauration à chaud.

### Configuration (`backup.properties`, même motif que `database.properties`)

```
backup.dir=${BOUTIQUE_BACKUP_DIR:}                 # vide => dérivé du .mv.db
backup.retention.days=${BOUTIQUE_BACKUP_RETENTION_DAYS:30}
backup.external.dir=${BOUTIQUE_BACKUP_EXTERNAL_DIR:}
backup.cloud.dir=${BOUTIQUE_BACKUP_CLOUD_DIR:}
backup.enabled=${BOUTIQUE_BACKUP_ENABLED:true}
```

## Ce qui est testé automatiquement vs manuel

- **Unitaire (JUnit 5, répertoire temp)** : dérivation des chemins ;
  `shouldBackupToday` (aucune sauvegarde du jour → vrai ; une sauvegarde du jour
  → faux) ; horodatage ; `performBackup` crée le fichier ; purge 30 j
  (déterministe via `Clock` fixe) ; `listBackups` tri ; `restore` (copie de
  sécurité + écrasement) ; détection « base changée ».
- **Manuel / Windows** : le `.bat` de restauration, le déclencheur 00h00 réel,
  l'intégration Tomcat `@PreDestroy`, clé USB réelle, dossier cloud synchronisé.

## Laissé à l'implémenteur

- Détails d'emplacement exacts (`backups/` frère de `data/`), noms de fichiers.
- Forme précise de la sonde de connectivité (timeout, hôte) — défaut raisonnable.
- Rendu JSP exact, dans le design system existant.
- `/backups/` ajouté au `.gitignore`.
