# ADR 0001 — Base de données : H2 en mode fichier embarquée

- Statut : Accepté
- Date : 2026-11-30
- Issue : [#2 — A1 — Migrer le stockage MySQL → H2 fichier embarquée](https://github.com/tky0065/boutique-java-ee/issues/2)

## Contexte

L'application utilisait MySQL 8 lancé via Docker (`docker-compose.yml`), avec
identifiants et URL JDBC codés en dur dans `PersistenceConfig`. Cette
dépendance impose d'exécuter un serveur de base de données et Docker, ce qui est
lourd pour un déploiement mono-poste hors-ligne d'une boutique.

## Décision

Remplacer MySQL par **H2 en mode fichier embarquée** :

- Toute la base tient dans un unique fichier `boutique.mv.db` ; la sauvegarde
  consiste à copier ce fichier.
- Fonctionnement 100 % hors-ligne, sans serveur ni Docker.
- URL JDBC par défaut : `jdbc:h2:file:./data/boutique;DB_CLOSE_DELAY=-1`.
  Le chemin est relatif au répertoire de travail de la JVM ; en production,
  fixer un chemin absolu via `BOUTIQUE_DB_URL`. `DB_CLOSE_DELAY=-1` évite que la
  base (non poolée, `DriverManagerDataSource`) se ferme à chaque fin de
  connexion.
- L'emplacement de la base et les identifiants sont **externalisés** dans
  `src/main/resources/database.properties`, chaque valeur étant surchargeable
  par variable d'environnement / propriété système (`BOUTIQUE_DB_URL`,
  `BOUTIQUE_DB_USERNAME`, `BOUTIQUE_DB_PASSWORD`, …). Aucun identifiant sensible
  n'est codé en dur.
- Le dépendance `mysql-connector-java` est retirée et remplacée par `com.h2database:h2`.
- `docker-compose.yml` est supprimé.
- Le schéma est créé automatiquement par Hibernate (`hbm2ddl.auto=update`) dans
  le fichier H2.
- **Démarrage à neuf** : pas de migration des données MySQL existantes.

Les entités JPA/Hibernate et le modèle de domaine restent inchangés ; seul le
dialecte (`org.hibernate.dialect.H2Dialect`) change.

## Conséquences

- Positif : installation et exécution triviales, aucune infrastructure externe,
  sauvegarde par simple copie de fichier, identifiants non codés en dur.
- Négatif : H2 n'est pas prévu pour un accès concurrent multi-processus ;
  convient à un déploiement mono-instance. Les données MySQL antérieures ne sont
  pas reprises (décision validée).
- Le fichier de base (`./data/`, `*.mv.db`) est ignoré par Git.
