# F8 — Paiements partiels, statut & créances — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Suivre les paiements partiels d'une vente (statut Payée/Partielle/Crédit, reste dû) et la créance par client.

**Architecture:** Nouvelle entité `Paiement` + enums `MoyenPaiement`/`StatutVente`. `Vente` gagne `montantPaye`/`statut` maintenus. Toute l'arithmétique argent vit dans `PaiementCalculator` (pur, testé unitairement). Services/repos suivent le motif EntityManager existant. Vues JSP réutilisent Bootstrap + tokens #11.

**Tech Stack:** Spring WebMVC 6.2, Java 21, JPA/Hibernate auto-DDL, JSP/JSTL, Gson, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-11-30-paiements-creances-design.md`

## Global Constraints

- Argent en `BigDecimal`, XOF **sans décimale**, comparaisons par `compareTo`, paiements `null` = zéro.
- Ne pas modifier : config H2 (`PersistenceConfig`), `pom.xml`, fichiers du design system (`theme.css`, `dashboard.css`).
- Aucune nouvelle dépendance ; JSON via Gson. Auto-DDL : aucun SQL de migration.
- Enums persistés `EnumType.STRING`. Accès par rôle via `RolePermissions` + `@RequiredRole`/`@RequiredPermission`.

## Review Focus

- **Versement supérieur au reste dû** → rejeté avec message clair (couvert Task 5).
- **Vente héritée (statut NULL)** → affichée Payée, jamais en créance (backfill, Task 6).
- **montantPaye null / total 0** → reste dû et statut déterministes, pas de NPE/division (Task 1).
- **Vente surpayée (montantPaye > total après édition de lignes)** → statut Payée, reste dû 0 (Task 1 + Task 4).
- **Client sans aucune créance** → vue affiche « aucune créance », pas d'erreur ni total null (Task 7).

---

### Task 1: Enums + `PaiementCalculator` (logique pure)

**Files:**
- Create: `src/main/java/com/enokdev/boutique/model/MoyenPaiement.java`, `model/StatutVente.java`, `service/PaiementCalculator.java`
- Test: `src/test/java/com/enokdev/boutique/service/PaiementCalculatorTest.java`

**Interfaces — Produces:**
- `enum MoyenPaiement { ESPECES, ORANGE_MONEY, MOOV_MONEY, WAVE, SANK }` avec `String getLibelle()`.
- `enum StatutVente { PAYEE, PARTIELLE, CREDIT }` avec `String getLibelle()`.
- `PaiementCalculator` (final, statique) :
  - `static BigDecimal resteDu(BigDecimal total, BigDecimal paye)` = `max(total−paye, 0)`, null→0.
  - `static StatutVente statut(BigDecimal total, BigDecimal paye)` : paye≤0→CREDIT ; total≤0 ou paye≥total→PAYEE ; sinon PARTIELLE.
  - `static BigDecimal resteDuVente(Vente v)` ; `static BigDecimal creance(Collection<Vente> ventes)` = somme des restes dus.

- [ ] **Step 1:** Écrire `PaiementCalculatorTest` : `resteDu_normal` (1000,400→600), `resteDu_surpaye_estZero` (1000,1200→0), `resteDu_payeNull_estTotal` (1000,null→1000), `resteDu_totalNull_estZero`, `statut_payeZero_estCredit`, `statut_partiel_estPartielle` (1000,400), `statut_complet_estPayee` (1000,1000), `statut_surpaye_estPayee` (1000,1200), `statut_total0_estPayee` (0,0), `creance_sommeDesRestesDus` (mélange Payée/Partielle/Crédit), `creance_listeVide_estZero`, `creance_null_estZero`. Comparaisons par `compareTo`.
- [ ] **Step 2:** Lancer → échec compilation (classes absentes).
- [ ] **Step 3:** Implémenter les deux enums (motif `Utilisateur.Role`) et `PaiementCalculator` (motif `MargeCalculator`, helper `nz`).
- [ ] **Step 4:** `sh ./mvnw -q -Dtest=PaiementCalculatorTest test` → PASS.
- [ ] **Step 5:** Commit.

### Task 2: Entité `Paiement` + `Vente.montantPaye`/`statut` + `PaiementRepository`

**Files:**
- Create: `model/Paiement.java`, `repository/PaiementRepository.java`
- Modify: `model/Vente.java` (ajoute `montantPaye` BigDecimal, `statut` StatutVente `@Enumerated(STRING)`)

**Interfaces:**
- Consumes: `MoyenPaiement`, `StatutVente` (Task 1).
- Produces:
  - `Paiement` : `id`, `@ManyToOne(optional=false) Vente vente`, `BigDecimal montant`, `LocalDateTime datePaiement`, `@Enumerated(STRING) MoyenPaiement moyenPaiement`, `String reference`. Lombok `@Getter/@Setter/@NoArgsConstructor/@AllArgsConstructor/@Builder`.
  - `PaiementRepository` (motif EntityManager) : `Paiement save(Paiement)`, `List<Paiement> findByVenteId(Long venteId)` (ordre `datePaiement` asc), `BigDecimal sumByVenteId(Long venteId)` (COALESCE 0).

- [ ] **Step 1:** Créer `Paiement`, ajouter les 2 champs à `Vente`, créer `PaiementRepository`.
- [ ] **Step 2:** `sh ./mvnw -q compile` → OK.
- [ ] **Step 3:** Commit.

### Task 3: Extension `RolePermissions` + GLOSSARY

**Files:**
- Modify: `config/RolePermissions.java`
- Create: `GLOSSARY.md` (racine)

- [ ] **Step 1:** Ajouter `PAIEMENT_LIRE`, `PAIEMENT_ENCAISSER` aux sets `ADMIN` et `VENDEUR`.
- [ ] **Step 2:** Créer `GLOSSARY.md` : Paiement, Moyen de paiement, Statut de vente, Reste dû, Versement, Créance.
- [ ] **Step 3:** `sh ./mvnw -q compile` → OK. Commit.

### Task 4: DTOs + `VenteService` (création avec règlement, édition)

**Files:**
- Modify: `dto/VenteDto.java` (ajoute `montantPaye`, `moyenPaiement` (String), `reference`), `dto/VenteResponse.java` (ajoute `statut`, `statutLibelle`, `montantPaye`, `resteDu`, `List<PaiementDto> paiements`), `service/VenteService.java`
- Create: `dto/PaiementDto.java`

**Interfaces:**
- Consumes: `PaiementCalculator`, `PaiementRepository`, enums.
- Produces: `PaiementDto` (`id`, `montant`, `datePaiementFormatted`, `moyenPaiement`, `moyenPaiementLibelle`, `reference`).

- [ ] **Step 1:** Créer `PaiementDto`, étendre `VenteDto`/`VenteResponse`.
- [ ] **Step 2:** `VenteService.save` : calcule `montantVerse` (défaut = total si null), borné `[0,total]` ; set `vente.montantPaye`/`statut` via calculator ; après `save`, si `montantVerse>0` crée un `Paiement` (moyen parse depuis DTO, défaut `ESPECES`). Injecter `PaiementRepository`.
- [ ] **Step 3:** `VenteService.update` : recalcule `statut` depuis total + `montantPaye` existant (préservé), ne crée pas de paiement.
- [ ] **Step 4:** `toVenteResponse` : renseigne `statut`, `statutLibelle`, `montantPaye`, `resteDu` (calculator), `paiements` (via `findByVenteId`).
- [ ] **Step 5:** `sh ./mvnw -q compile` → OK. Commit.

### Task 5: `PaiementService` + endpoint d'encaissement

**Files:**
- Create: `service/PaiementService.java`
- Modify: `controller/VenteController.java`

**Interfaces:**
- Consumes: `PaiementRepository`, `VenteRepository`, `PaiementCalculator`.
- Produces: `PaiementService.enregistrerVersement(Long venteId, BigDecimal montant, MoyenPaiement moyen, String reference)` : valide `montant>0` et `montant<=resteDu` (sinon `IllegalArgumentException`), crée le `Paiement`, `vente.montantPaye += montant`, recalcule `statut`, sauvegarde. `BigDecimal totalCreanceParClient(Long clientId)` délègue au repo.

- [ ] **Step 1:** Ajouter à `PaiementRepository`/`VenteRepository` : `List<Vente> findByClientId(Long)`, `BigDecimal totalCreanceParClient(Long)` (`SUM(montantTotal−montantPaye)` where statut≠PAYEE), `List<Object[]> creancesGroupeesParClient()` (client, SUM reste) GROUP BY client HAVING >0.
- [ ] **Step 2:** Implémenter `PaiementService`.
- [ ] **Step 3:** `VenteController` : `@PostMapping("/{id}/paiements")` `@RequiredPermission("PAIEMENT_ENCAISSER")` `@RequiredRole({VENDEUR,ADMIN})` — params `montant`, `moyenPaiement`, `reference` ; flash succès/erreur ; redirect `/ventes/{id}`.
- [ ] **Step 4:** `sh ./mvnw -q compile` → OK. Commit.

### Task 6: Backfill des ventes héritées

**Files:**
- Create: `config/PaiementMigrationRunner.java`
- Modify: `repository/VenteRepository.java`, `service/PaiementService.java`

- [ ] **Step 1:** `VenteRepository.initialiserVentesHeritees()` : `UPDATE Vente v SET v.montantPaye = v.montantTotal, v.statut = PAYEE WHERE v.statut IS NULL`, retourne le nombre. `PaiementService.initialiserVentesHeritees()` délègue.
- [ ] **Step 2:** `PaiementMigrationRunner` (motif `ClientMigrationRunner`, `@EventListener(ContextRefreshedEvent)`, try/catch non bloquant).
- [ ] **Step 3:** `sh ./mvnw -q compile` → OK. Commit.

### Task 7: Vues

**Files:**
- Create: `controller/CreanceController.java`, `webapp/views/creances/liste.jsp`, `views/creances/liste-content.jsp`
- Modify: `views/ventes/form-content.jsp`, `views/ventes/detail-content.jsp`, `views/ventes/liste-content.jsp`, `views/clients/detail-content.jsp`, `views/layout/sidebar.jsp`, `controller/ClientController.java` (passe la créance au modèle detail)

- [ ] **Step 1:** `ventes/form-content` : section « Règlement » (montant payé prérempli au total via JS, select moyen, référence).
- [ ] **Step 2:** `ventes/detail-content` : lignes Statut (badge)/Payé/Reste dû ; historique paiements ; formulaire encaissement si reste dû>0.
- [ ] **Step 3:** `ventes/liste-content` : colonne Statut (badge).
- [ ] **Step 4:** `ClientController.detailClient` : ajoute `creance` + `ventesCreance` (via service) au modèle ; remplir carte Créances de `clients/detail-content`.
- [ ] **Step 5:** `CreanceController` `@GetMapping("/creances")` `@RequiredPermission("PAIEMENT_LIRE")` ; vue liste ; lien sidebar.
- [ ] **Step 6:** `sh ./mvnw -q package` (build + tests) → OK. Commit.

### Task 8: Vérification finale

- [ ] **Step 1:** `sh ./mvnw clean package` → BUILD SUCCESS, tests verts.
- [ ] **Step 2:** Revue de code par un modèle différent (sonnet). Corriger critiques/importants, relancer le build.
