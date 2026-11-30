# F8 — Paiements partiels, statut de vente & créances (issue #15)

## Intention et pourquoi

Les boutiques vendent souvent **à crédit** : le client emporte la marchandise
et paie en plusieurs **versements**. Aujourd'hui une `Vente` est implicitement
soldée dès sa création (aucune notion de paiement). On veut suivre les
paiements partiels, afficher le **statut** d'une vente (Payée / Partielle /
Crédit) et son **reste dû**, et consulter rapidement la **créance** d'un client
(somme de ses restes dus). C'est la base de F9 (relances / recouvrement).

Dépend de l'entité `Client` (#7). Monnaie : **XOF (FCFA), sans décimales**.

## Objectifs

- Entité `Paiement` : montant, date, moyen de paiement, référence facultative.
- Moyens : **espèces** + mobile money **Orange / Moov / Wave / Sank**, avec
  référence saisie manuellement (nullable).
- `Vente` porte un **statut** (Payée / Partielle / Crédit) et un **montant payé**
  maintenus à jour ; **reste dû = montant total − montant payé**.
- Vendre à crédit (ou payer partiellement) à la caisse, puis **encaisser des
  versements ultérieurs** ; le statut et le reste dû se recalculent.
- **Créance d'un client = somme des restes dus** de ses ventes, consultable sur
  sa fiche + une vue d'ensemble des créances.

## Non-objectifs / anti-objectifs

- Pas de relances automatiques, d'échéancier, ni d'intérêts (hors F8).
- Pas de remboursement / avoir / paiement négatif.
- Ne pas modifier la config H2, le `pom.xml`, ni les fichiers du design system.
- Ne pas changer le calcul du chiffre d'affaires : le CA reste la somme des
  `montantTotal` (le paiement ne change pas le fait que la vente a eu lieu).
- Pas de nouvelle dépendance ; sérialisation JSON via Gson (déjà présent).

## Contraintes

- Spring WebMVC 6.2, Java 21, JPA/Hibernate **auto-DDL** (la table `paiements`
  et les colonnes `ventes.montant_paye` / `ventes.statut` apparaissent seules,
  **aucun SQL de migration**). Vues JSP + JSTL `jakarta.tags.*`. Accès par rôle
  via `RolePermissions` + annotations `@RequiredRole` / `@RequiredPermission`.
- Argent en `BigDecimal`, comparaisons par `compareTo`, pas de décimales XOF ;
  paiements `null` traités comme zéro.

## Modèle de domaine (décisions — mes choix de concepteur)

**`MoyenPaiement` (enum, libellé)** : `ESPECES`, `ORANGE_MONEY`, `MOOV_MONEY`,
`WAVE`, `SANK`. Persisté `EnumType.STRING`.

**`StatutVente` (enum, libellé)** : `PAYEE`, `PARTIELLE`, `CREDIT`. `STRING`.

**`Paiement`** (table `paiements`) :
- `id`
- `vente` `@ManyToOne(optional=false)` → FK `vente_id`
- `montant` `BigDecimal` non nul
- `datePaiement` `LocalDateTime` non nul
- `moyenPaiement` `MoyenPaiement` non nul (`STRING`)
- `reference` `String` nullable (réf. mobile money, saisie manuelle)

**`Vente`** gagne deux colonnes **maintenues** (nullable en base pour l'auto-DDL
sur les lignes héritées, mais toujours renseignées par le service) :
- `montantPaye` `BigDecimal` — somme des versements encaissés.
- `statut` `StatutVente` (`STRING`).

> Invariant : `montantPaye == somme des montants des Paiement de la vente`, et
> `statut == PaiementCalculator.statut(montantTotal, montantPaye)`.
> On maintient `montantPaye` de façon incrémentale (pas de collection mappée sur
> `Vente`, pour éviter tout chargement paresseux en JSP) ; l'historique est lu
> explicitement via `PaiementRepository.findByVenteId`.

## Logique pure testable : `PaiementCalculator`

Classe finale, statique, **sans accès base** (comme `MargeCalculator`), cœur des
tests unitaires :
- `resteDu(total, paye)` = `max(total − paye, 0)`, null-safe (null → 0).
- `statut(total, paye)` :
  - `paye <= 0` → `CREDIT`
  - `total <= 0` **ou** `paye >= total` → `PAYEE`
  - sinon → `PARTIELLE`
- `resteDuVente(Vente)` et `creance(Collection<Vente>)` = somme des restes dus.

## Flux

**Création d'une vente** (`VenteService.save`) : `VenteDto` gagne `montantPaye`
(montant réglé maintenant), `moyenPaiement`, `reference`.
- `montantVerse` = `venteDto.montantPaye`, **par défaut = montantTotal** si absent
  (rétro-compatibilité : une vente sans info de règlement = payée comptant).
  Borné à `[0, montantTotal]`.
- `vente.montantPaye = montantVerse` ; `vente.statut = statut(total, montantVerse)`.
- Après sauvegarde de la vente, si `montantVerse > 0` : crée un `Paiement`
  (moyen par défaut `ESPECES`, référence éventuelle).

**Édition des lignes** (`VenteService.update`) : recalcule `montantTotal`, **ne
touche pas** aux paiements déjà encaissés, recalcule `statut`. Aucun paiement créé.

**Encaissement d'un versement** (`PaiementService.enregistrerVersement`) :
- Valide `montant > 0` et `montant <= resteDu` (sinon erreur explicite).
- Crée le `Paiement`, fait `vente.montantPaye += montant`, recalcule `statut`.

**Backfill des ventes héritées** : au démarrage (runner calqué sur
`ClientMigrationRunner`), `UPDATE Vente SET montantPaye = montantTotal,
statut = PAYEE WHERE statut IS NULL` — idempotent, non bloquant. Les ventes
antérieures à F8 apparaissent ainsi **Payées**, pas en créance.

## Accès par rôle (extension de `RolePermissions`, cf. #7)

Nouvelles permissions : `PAIEMENT_LIRE`, `PAIEMENT_ENCAISSER` accordées à
`ADMIN` et `VENDEUR` (la caisse encaisse ; `GESTIONNAIRE_STOCK` non concerné).

## Vues (réutilisent Bootstrap + tokens du design #11)

Badges statut : `PAYEE`→succès (vert), `PARTIELLE`→avertissement (ambre),
`CREDIT`→danger (rouge).
- `ventes/form` : section « Règlement » (montant payé prérempli au total, moyen,
  référence).
- `ventes/detail` : lignes Statut / Payé / Reste dû ; historique des paiements ;
  si reste dû > 0, formulaire « Encaisser un versement ».
- `ventes/liste` : colonne **Statut** (badge).
- `clients/detail` : carte **Créances** remplie (total + liste des ventes non
  soldées avec reste dû).
- `creances` : vue d'ensemble (une requête `GROUP BY client`) listant les clients
  débiteurs et leur créance totale — base de F9. Lien dans la barre latérale.

## Tests

- **`PaiementCalculatorTest`** (unitaire, déterministe) : reste dû (normal,
  surpayé→0, null→0), transitions de statut (0→Crédit, partiel→Partielle,
  complet/surpayé→Payée, total 0→Payée), agrégation de créance (somme des restes
  dus, mélange de statuts, liste vide/null→0). `BigDecimal`, XOF sans décimale.

## Laissé au constructeur

- Détails d'ergonomie JS du formulaire de règlement (préremplissage au total).
- Libellés exacts et icônes Bootstrap.
- Pagination éventuelle de la vue créances (non requise au volume boutique).

## Glossaire

Termes ajoutés à `GLOSSARY.md` : Paiement, Moyen de paiement, Statut de vente,
Créance, Reste dû, Versement.
