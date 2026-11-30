# Plan — Données de démonstration & guide (issue #19 — F14)

Spec : `docs/superpowers/specs/2026-11-30-donnees-demo-design.md`.

## Tâches (une seule unité cohérente, réalisation directe)

1. **Registre de traçabilité** — `model/DemoDataMarker.java` (+ enum `TypeEntite`)
   et `repository/DemoDataMarkerRepository.java` (save/count/findReferenceIdsByType/deleteAll).
   Table `demo_data_marker` créée par l'auto-DDL Hibernate.
2. **Bascule** — `config/DemoDataToggle.java` : analyse pure (`estActive`) +
   résolution propriété système / variable d'environnement (`estActiveDansEnvironnement`).
3. **Service** — `service/DemoDataService.java` : `chargerDonneesDemo` (idempotent,
   8 produits / 4 clients / 2 livraisons / 6 ventes / 1 utilisateur, FCFA sans
   décimales), `effacerDonneesDemo` (effacement FK-safe scoping sur le registre),
   `estChargee`.
4. **Runner de démarrage** — `config/DemoDataRunner.java` :
   `@EventListener(ContextRefreshedEvent)`, gate sur la bascule, try/catch non
   bloquant (même style que `ClientMigrationRunner`).
5. **Guide FR** — `docs/guide-demarrage.md`.
6. **Tests** — `DemoDataToggleTest` (pur) et `DemoDataServiceTest` (H2 `@TempDir` :
   chargement, idempotence, effacement complet, préservation hors-démo, no-op).

## Commandes de validation
- `sh ./mvnw -q test` (tests unitaires) ; `sh ./mvnw -q package` (build WAR).

## Contraintes respectées
- Pas de modification de `database.properties`, `persistence.xml`, `pom.xml`, ni
  du système de design. Défaut OFF. Entités et dépôts existants réutilisés.