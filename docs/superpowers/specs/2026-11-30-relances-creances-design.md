# F9 — Relances des créances (issue #20)

## Intention et pourquoi
Aider le **Gérant (ADMIN)** à relancer les clients à crédit. On part de la vue
d'ensemble des créances livrée par #15 (F8) et on l'outille pour l'action :
trier pour prioriser, filtrer pour retrouver un client, imprimer/exporter la
liste pour la traiter hors écran, et préparer un message de relance
WhatsApp/SMS prêt à envoyer.

On **étend** la fondation #15 (`CreanceController`, `creances/*`,
`VenteRepository.creancesGroupeesParClient`) — on ne réimplémente pas.

## Objectifs
- Liste des clients avec reste dû, **triable** par montant (défaut, décroissant)
  et par **ancienneté** (le plus ancien impayé d'abord).
- **Ancienneté** = âge (en jours) de la vente non soldée la plus ancienne du
  client (`MIN(dateVente)` parmi les ventes où reste dû > 0).
- **Filtre** texte sur nom / téléphone.
- **Impression** (bouton `window.print()` sur la vue) et **export PDF** de la
  liste (réutilise la pile iText existante, comme `RapportController`).
- Par client : **lien de relance WhatsApp** (`wa.me`) avec un message pré-rempli
  (XOF sans décimale, français). Aucun envoi réel — juste un lien préparé.

## Non-objectifs / anti-objectifs
- Pas d'envoi automatique de SMS/WhatsApp (seulement un lien préparé).
- Pas d'historique des relances, pas de planification.
- Pas de modification du schéma H2, du `pom.xml`, ni des fichiers du design
  system (#11).
- Ne pas casser l'accès VENDEUR à la liste de base livrée par #15.

## Réservation d'accès (rôles)
- La **liste** `/creances` (consultation, tri, filtre, ancienneté) reste
  accessible à **VENDEUR + ADMIN** (le vendeur encaisse : #15), enrichie en
  place. Ces ajouts sont de simples aides en lecture.
- Les **actions de relance réservées au Gérant** : l'**export PDF**
  (`/creances/pdf`, `@RequiredRole(ADMIN)` au niveau méthode — surcharge la
  classe) et les **boutons de relance WhatsApp + PDF** dans la vue
  (conditionnés par `sessionScope.userRole == 'ADMIN'`). L'impression navigateur
  reste disponible à tous.

## Constantes du domaine
- Argent en `BigDecimal`, **XOF sans décimale**, libellé `FCFA`, français.
- Un `montantPaye` null vaut zéro (cohérent avec `PaiementCalculator`).

## Conception

### Données
`CreanceClientDto` (étendu) :
- existants : `clientId`, `clientNom`, `clientTelephone`, `totalCreance`,
  `nombreVentes`.
- ajouts : `dateVentePlusAncienne` (`LocalDateTime`, vente non soldée la plus
  ancienne) ; `ancienneteJours` (`Integer`, calculé hors JPQL).
- Nouveau constructeur **6 arguments** pour le `SELECT new ...` JPQL
  (les 5 champs actuels + `MIN(v.dateVente)`). Lombok `@AllArgsConstructor`
  garde le constructeur complet (arité différente).

### Repository
`VenteRepository.creancesGroupeesParClient()` : ajoute `MIN(v.dateVente)` au
`SELECT new CreanceClientDto(...)`. Tri SQL inchangé (montant décroissant) ;
le tri applicatif se fait ensuite (jeu de résultats = nb de clients débiteurs,
largement < 10 s).

### Logique pure testable — `RelanceCreances` (nouvelle classe utilitaire)
Méthodes statiques sans accès base (comme `PaiementCalculator`), unitairement
testables :
- `ancienneteJours(LocalDateTime plusAncienne, LocalDate aujourdhui)` → `int`
  (0 si null ; jamais négatif).
- `trier(List<CreanceClientDto>, String critere)` → copie triée : `"anciennete"`
  = plus ancien d'abord (ancienneté desc, puis montant desc) ; sinon/`"montant"`
  = montant décroissant (défaut), null traité comme zéro.
- `filtrer(List<CreanceClientDto>, String q)` → filtre insensible à la casse sur
  nom + téléphone ; `q` vide/null → liste inchangée.
- `messageRelance(CreanceClientDto)` → texte français avec nom + montant formaté.
- `lienWhatsApp(String telephone, String message)` → URL `https://wa.me/<digits>?text=<urlencoded>`
  ; `null` si téléphone vide. Normalise le numéro (ne garde que les chiffres).

### Service
`PaiementService.creancesParClient(String tri, String filtre)` :
récupère la liste, calcule `ancienneteJours` par client, filtre puis trie via
`RelanceCreances`. L'ancienne surcharge sans argument reste (compat #15) ou est
remplacée par un appel par défaut.

### Controller
`CreanceController` :
- `GET /creances` : params optionnels `tri` et `q` ; calcule le total sur la
  liste **filtrée** ; ajoute `tri`, `q`, `creances`, `totalGeneral` au modèle.
- `GET /creances/pdf` (`@RequiredRole(ADMIN)`) : même liste triée/filtrée,
  génère un PDF iText (tableau Client / Téléphone / Ventes dues / Ancienneté /
  Créance + total), `Content-Disposition: attachment`.

### Vue (`creances/liste-content.jsp`)
- Barre d'outils : formulaire GET (champ `q` + `tri` en hidden), liens de tri
  sur les en-têtes de colonnes (conservent `q`), bouton **Imprimer**
  (`window.print()`), bouton **PDF** (ADMIN).
- Colonne **Ancienneté** (`ancienneteJours` + libellé « j »).
- Par ligne (ADMIN) : bouton **Relancer** → lien `wa.me` (nouvel onglet) si
  téléphone présent.
- `fn:escapeXml` sur toutes les données client (déjà en place).

## Ce qui est laissé au constructeur
- Formulation exacte du message de relance (français, courtois).
- Style visuel fin des boutons (classes Bootstrap existantes du design system).

## Tests (unitaires, `RelanceCreancesTest`)
- tri par montant (décroissant, null=0) ;
- tri par ancienneté (plus ancien d'abord) ;
- filtre par nom et par téléphone (casse, vide) ;
- `ancienneteJours` (normal, null, même jour) ;
- `lienWhatsApp` (numéro normalisé, message encodé, téléphone vide → null) ;
- montants `BigDecimal` comparés via `compareTo`.

## Vérification
`sh ./mvnw package` (compile + tests). Critère d'acceptation : liste
consultable < 10 s et imprimable (impression navigateur + PDF).
