# Guide de déploiement — Gestion Boutique

Application de gestion de boutique **100 % hors-ligne**, mono-poste.

## 1. Architecture

| Élément | Détail |
|---|---|
| Langage / runtime | **Java 21** |
| Framework | **Spring WebMVC 6.2** (pas de Spring Boot), vues **JSP + Bootstrap 5** |
| Build | **Maven** (wrapper `./mvnw`), artefact **WAR** (`boutique-<version>.war`) |
| Serveur d'application | **Apache Tomcat 11** (Jakarta Servlet 6.1 / JSP 4.0 — **Tomcat 10 ne convient pas**) |
| Base de données | **H2 en mode fichier embarqué** — toute la base tient dans un seul fichier `boutique.mv.db` (voir `docs/adr/0001-base-de-donnees-h2-fichier-embarquee.md`) |
| Schéma | créé/maintenu automatiquement par Hibernate (`hbm2ddl.auto=update`) — **aucun script SQL de migration** |

> **Sauvegarde = copier le fichier `boutique.mv.db`.** Aucune installation de serveur de base, de Docker ou d'accès Internet n'est nécessaire.

---

## 2. Prérequis

- **Déploiement Windows mono-poste (option A)** : aucun prérequis sur le poste cible (Java, Tomcat et la base sont embarqués). Seul le poste qui **construit** l'installeur a besoin de Java 21 + Maven + Internet (téléchargements mis en cache).
- **Déploiement manuel (option B)** : Java 21 (JDK) et Apache Tomcat 11 sur la machine cible.

---

## 3. Option A — Installeur Windows autonome (recommandé, mono-poste)

Produit un ZIP contenant l'application + **Tomcat 11 embarqué** + **JRE 21 embarqué** (issue #9).

### Construire l'installeur (sur un poste de build avec Internet)

```bash
./mvnw -Pwindows-dist -DskipTests verify
```

Résultat : `target/dist/Boutique-Setup-Windows-<version>.zip`.

Le profil `windows-dist` (inactif par défaut) télécharge Tomcat 11.0.29 et le JRE Temurin 21 (avec cache + vérification d'empreinte SHA), puis assemble le ZIP. **Aucun binaire n'est committé dans Git.**

### Installer sur le poste caisse (Windows 10/11 x64)

1. Copier le ZIP sur le poste, le décompresser.
2. Lancer **`install.bat`** (accepter l'élévation UAC). Il installe dans `C:\Boutique`, crée les raccourcis **Bureau + Menu Démarrer**, et propose le démarrage automatique avec Windows.
3. Démarrer via le raccourci : le serveur se lance et le navigateur s'ouvre sur **http://localhost:8080**.

Scripts fournis dans `packaging/windows/` : `install.bat`, `start-boutique.bat`, `stop-boutique.bat`, `uninstall.bat`, `restore-boutique.bat`, `Boutique.vbs` (lanceur silencieux). Mode d'emploi utilisateur : `packaging/windows/README.txt`.

> `./mvnw package` (sans le profil) reste rapide et hors-ligne et ne produit que le WAR.

---

## 4. Option B — Déploiement manuel sur Tomcat 11

Pour un serveur Linux/Windows, un poste de test, ou une intégration existante.

1. **Construire le WAR** :
   ```bash
   ./mvnw clean package
   ```
   → `target/boutique-<version>.war`.

2. **Installer Tomcat 11** (Java 21 requis). Définir `JAVA_HOME` sur le JDK 21.

3. **Configurer l'emplacement de la base** (voir §5) — en production, **toujours un chemin absolu** :
   ```bash
   export BOUTIQUE_DB_URL="jdbc:h2:file:/var/lib/boutique/boutique;DB_CLOSE_DELAY=-1"
   ```
   (sous Windows : `set BOUTIQUE_DB_URL=jdbc:h2:file:C:\Boutique\data\boutique;DB_CLOSE_DELAY=-1`)

4. **Déployer** le WAR. Pour servir l'application à la racine (`http://host:8080/`), copier le WAR en `ROOT.war` :
   ```bash
   cp target/boutique-<version>.war $CATALINA_BASE/webapps/ROOT.war
   ```

5. **Démarrer** Tomcat (`bin/startup.sh` / `startup.bat`). Au premier démarrage, Hibernate crée le schéma dans le fichier H2.

6. Ouvrir **http://localhost:8080/auth/login** (la racine `/` n'est pas mappée ; le point d'entrée est `/auth/login`).

> **Important** : le chemin par défaut `./data/boutique` est relatif au répertoire de travail de la JVM (souvent `$CATALINA_BASE/bin`, **pas** la racine du projet). Fixez un chemin absolu via `BOUTIQUE_DB_URL` pour maîtriser l'emplacement du fichier de base et des sauvegardes.

---

## 5. Configuration (variables d'environnement)

Toutes les clés de `src/main/resources/database.properties` et `backup.properties` sont surchargeables par **variable d'environnement** ou propriété système JVM. Les valeurs par défaut conviennent au développement ; **aucun identifiant sensible n'est codé en dur**.

### Base de données

| Variable | Défaut | Rôle |
|---|---|---|
| `BOUTIQUE_DB_URL` | `jdbc:h2:file:./data/boutique;DB_CLOSE_DELAY=-1` | Emplacement du fichier H2. **Mettre un chemin absolu en production.** |
| `BOUTIQUE_DB_USERNAME` | `sa` | Utilisateur H2 |
| `BOUTIQUE_DB_PASSWORD` | *(vide)* | Mot de passe H2 |
| `BOUTIQUE_DB_DDL_AUTO` | `update` | Gestion du schéma Hibernate |
| `BOUTIQUE_DB_SHOW_SQL` | `true` | Journalisation SQL (mettre `false` en production) |

> `DB_CLOSE_DELAY=-1` garde la base ouverte tant que la JVM vit (la source n'est pas poolée) ; à conserver dans l'URL.

### Sauvegardes (voir §7)

| Variable | Défaut | Rôle |
|---|---|---|
| `BOUTIQUE_BACKUP_ENABLED` | `true` | Active les sauvegardes automatiques |
| `BOUTIQUE_BACKUP_DIR` | *(dérivé)* | Dossier des sauvegardes (défaut : dossier `backups` frère de `data`) |
| `BOUTIQUE_BACKUP_RETENTION_DAYS` | `30` | Rétention ; au-delà, purge automatique |
| `BOUTIQUE_BACKUP_EXTERNAL_DIR` | *(vide)* | Copie supplémentaire (dossier / clé USB), ignorée en silence si absente |
| `BOUTIQUE_BACKUP_CLOUD_DIR` | *(vide)* | Copie cloud (dossier OneDrive/Drive synchronisé), tentée si Internet dispo |

### Données de démonstration

| Variable | Défaut | Rôle |
|---|---|---|
| `BOUTIQUE_DEMO_DATA` | `false` | `true` charge un jeu de démo (8 produits, clients, ventes). **Laisser `false` en production.** |

---

## 6. Première utilisation

- **Créer le premier compte** via l'écran **« Créer un compte »** (`/auth/register`), puis se connecter sur `/auth/login`.
- Rôles disponibles : **Gérant (ADMIN)**, Gestionnaire de stock, Vendeur. Les indicateurs sensibles (coût d'achat, marge, rapports, clôture de caisse, relances de créances) sont **réservés au Gérant**.
- **Changement rapide de vendeur** à la caisse : un vendeur peut définir un **PIN** (depuis son profil) et reprendre la caisse sans retaper son mot de passe.
- **Accessibilité** : bascule « Grands caractères » / « Contraste renforcé » dans l'en-tête (mémorisée par poste).

### Données de démonstration (facultatif)

Pour une prise en main avec des données réalistes :

```bash
export BOUTIQUE_DEMO_DATA=true   # puis démarrer l'application
```

Compte de démonstration créé : **`demo` / `demo`** (rôle Gérant).

> ⚠️ **Avant la mise en production** : désactiver (`BOUTIQUE_DEMO_DATA=false`) pour effacer proprement les données de démo, et **supprimer le compte `demo`** (mot de passe public). Un guide pas-à-pas en français est disponible dans `docs/guide-demarrage.md`.

---

## 7. Sauvegarde & restauration (issue #10)

La sauvegarde est une **copie horodatée** du fichier `boutique.mv.db` dans le dossier `backups/`, déclenchée automatiquement :

1. à **00 h 00** si le poste est allumé ;
2. à la **fermeture** de l'application ;
3. au **premier démarrage du jour** si aucune sauvegarde du jour n'existe (rattrapage si le poste était éteint à minuit).

- **Rétention 30 jours** (purge automatique), copie USB/cloud optionnelle (voir §5).
- Une sauvegarde manuelle et la liste des sauvegardes sont disponibles dans l'application (menu **Sauvegardes**, réservé au Gérant).

### Restauration en une commande

- **Windows** : `packaging/windows/restore-boutique.bat` (liste les sauvegardes, restaure celle choisie ; une copie de sécurité `*-pre-restore-*` est créée avant écrasement).
- **Ligne de commande (tout OS)** : la classe `BackupCli` (JDK pur, sans Tomcat), par exemple :
  ```bash
  java -cp "<webapp>/WEB-INF/classes:<webapp>/WEB-INF/lib/*" \
       com.enokdev.boutique.backup.BackupCli --list
  java -cp "..." com.enokdev.boutique.backup.BackupCli --restore <nom-sauvegarde>
  ```
  (restaurer **application arrêtée**). `--dir <chemin>` permet de restaurer depuis une clé USB.

---

## 8. Mise à jour

1. Construire le nouveau WAR (`./mvnw clean package`) ou le nouvel installeur.
2. **Sauvegarder** le fichier `boutique.mv.db` (ou laisser la sauvegarde à la fermeture s'exécuter).
3. Arrêter l'application, remplacer `ROOT.war` (ou relancer `install.bat`), redémarrer.

Le schéma est mis à jour automatiquement par Hibernate (`hbm2ddl.auto=update`) ; **les données sont conservées** (le fichier H2 n'est pas touché par la mise à jour du code).

---

## 9. Dépannage

| Symptôme | Cause / solution |
|---|---|
| Les pages renvoient **HTTP 500** sur un vieux Tomcat | L'application exige **Tomcat 11** (Jakarta Servlet 6.1 / JSP 4.0). Tomcat 9/10 ne conviennent pas. |
| `http://host:8080/` renvoie 404 | Normal : le point d'entrée est **`/auth/login`**. |
| Le port 8080 est déjà pris | Modifier le connecteur dans `conf/server.xml` de Tomcat, ou libérer le port. |
| La base n'est pas à l'emplacement attendu | `./data/boutique` est **relatif au répertoire de travail de la JVM**. Fixer `BOUTIQUE_DB_URL` en absolu. |
| « Base verrouillée » / `FileLock` au démarrage | Une autre instance utilise déjà le fichier H2 (mono-poste : une seule JVM à la fois). Arrêter l'instance précédente. |
| Aucune sauvegarde produite | Vérifier `BOUTIQUE_BACKUP_ENABLED=true` et les droits d'écriture sur le dossier `backups/`. |

---

*Architecture mono-poste assumée (H2 embarqué ne gère pas l'accès concurrent multi-postes). Le passage multi-postes nécessiterait de revenir sur la décision H2 fichier — voir `docs/adr/0001-base-de-donnees-h2-fichier-embarquee.md`.*
