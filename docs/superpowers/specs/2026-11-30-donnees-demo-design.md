# F14 — Données de démonstration & guide de démarrage (issue #19)

## Problème
Faciliter la prise en main d'une installation fraîche de la Boutique : fournir
un jeu de données de démonstration réaliste (produits, clients, ventes,
livraisons) permettant d'explorer immédiatement l'application, puis pouvoir
l'effacer **proprement** avant la mise en production. Ajouter un court guide de
démarrage en français.

## Critères d'acceptation (issue #19)
- Jeu de **données de démonstration** (produits, quelques ventes/clients)
  activable/désactivable.
- **Guide de démarrage** en français (premiers pas : créer un produit, faire une
  vente, imprimer une facture, faire une sauvegarde).
- Les données de démo peuvent être chargées **puis effacées proprement** avant
  mise en production.

## Décisions de conception

### Bascule (toggle) : variable d'environnement `BOUTIQUE_DEMO_DATA`
Suit la convention du projet (`BOUTIQUE_DB_URL`, etc. dans `database.properties`,
surchargeables par variable d'environnement **ou** propriété système JVM).

- `BOUTIQUE_DEMO_DATA=true` → au démarrage, **charge** les données de démo
  (idempotent : ne recharge pas si déjà présentes).
- Non définie / `false` (défaut) → au démarrage, **efface** les données de démo
  si elles existent (sinon no-op). Un simple `false` + redémarrage suffit donc à
  nettoyer la base avant production.

La valeur par défaut est **OFF** : aucune donnée de démo n'est semée sur une
installation qui n'a rien demandé. La lecture se fait via propriété système
(prioritaire, pour les tests) puis variable d'environnement, sans modifier
`database.properties` (fichier de config H2 à ne pas toucher).

### Identification sûre des lignes de démo : registre `demo_data_marker`
Pour garantir qu'un effacement **ne touche que** les données de démo (jamais les
vraies données saisies par l'utilisateur), chaque ligne semée est enregistrée
dans une petite table interne `demo_data_marker (type_entite, reference_id)`.
L'effacement relit ce registre et supprime les lignes référencées dans un ordre
respectant les clés étrangères, puis vide le registre. L'idempotence du
chargement repose sur ce registre : s'il est non vide, la démo est déjà chargée.

Ordre d'effacement (FK-safe) : ventes (lignes en cascade) → livraisons (lignes
en cascade) → clients (après détachement des ventes) → produits → utilisateur
de démo. Puis suppression des marqueurs.

### Contenu semé (réaliste, FR, montants en FCFA sans décimales)
- 1 utilisateur de démo (`identifiant=demo`, mot de passe `demo` haché BCrypt,
  rôle `ADMIN`, matricule `DEMO-001`) pour pouvoir se connecter sur une base
  neuve.
- 8 produits d'une boutique d'alimentation générale (riz, huile, sucre, lait,
  savon, café Touba, thé, cahier…) avec prix de vente, prix d'achat (marge),
  stock et seuil d'alerte (dont un sous le seuil pour illustrer les alertes).
- 4 clients (nom, téléphone, quartier, ville).
- 2 livraisons fournisseurs avec lignes.
- 6 ventes réparties sur les jours récents (certaines rattachées à un client,
  d'autres « Client de passage »), avec lignes, pour peupler tableau de bord et
  rapports.

Les entités sont construites directement via les dépôts existants (dates
maîtrisées, stock final déterministe), sans passer par `VenteService.save`
(qui force la date du jour).

### Guide de démarrage
Document Markdown `docs/guide-demarrage.md` (FR) : premiers pas — se connecter,
créer un produit, enregistrer une livraison, faire une vente, imprimer une
facture/ticket, faire une sauvegarde (copie du fichier H2), et activer/désactiver
les données de démo.

## Hors périmètre
- Aucune modification de la configuration H2 (`database.properties`,
  `persistence.xml`), du `pom.xml` ni du système de design.
- Pas d'écran d'administration dédié : la bascule par variable d'environnement
  couvre le chargement **et** l'effacement.

## Tests
- `DemoDataToggleTest` : analyse pure du drapeau (true/1/oui/on, défaut false).
- `DemoDataServiceTest` : contre une base H2 temporaire (`@TempDir`), vérifie le
  chargement (lignes + registre créés), l'idempotence (pas de doublon au 2e
  appel), l'effacement (toutes les lignes de démo + le registre supprimés), et
  la préservation d'une ligne hors-démo lors de l'effacement.
