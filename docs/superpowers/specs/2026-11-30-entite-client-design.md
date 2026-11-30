# F7 — Entité Client & annuaire clients (issue #7)

Dépôt : `tky0065/boutique-java-ee` · Issue : #7 · Branche : `issue-7-entite-client`
Base : master (contient #2 H2, #4 marge, #3 design, #5 étiquettes).

## Intention & pourquoi

Aujourd'hui une vente stocke le client en texte libre (`Vente.nomClient`).
Impossible de retrouver l'historique d'un client, de tenir un annuaire, ou
(plus tard, F8) d'afficher les créances par client. On introduit une vraie
entité `Client` et un annuaire, tout en préservant les ventes existantes.

## Objectifs

- Entité `Client` (nom obligatoire ; téléphone, quartier, ville optionnels).
- CRUD + recherche clients (annuaire).
- Rattacher une vente à un client depuis la caisse (choisir OU créer vite).
- Compatibilité : migrer le `nomClient` libre existant vers des `Client`.
- Poser la base des créances par client (F8).

## Non-objectifs / anti-objectifs

- Pas de refonte visuelle globale (c'est #11) — mais les **nouvelles** pages
  clients utilisent les tokens/composants du design system (`theme.css`).
- Pas de modif de la config H2 ni du `pom.xml` (packaging fixé en #9).
- Pas de SQL de migration : Hibernate `hbm2ddl=update` crée la table `clients`
  et la FK `ventes.client_id` au démarrage.
- Pas de gestion des créances/solde ici (F8).
- Échec : perdre ou corrompre des ventes existantes ; rendre la caisse plus
  lente ou obligatoire à remplir pour un client de passage.

## Décisions (résolues depuis le code)

### Modèle `Client`
`id`, `nom` (NotBlank), `telephone` (opt.), `quartier` (opt.), `ville` (opt.).
Table `clients`. Pattern identique à `Produit` (Lombok builder, EntityManager).

### Relation Vente → Client
- Ajout `@ManyToOne @JoinColumn(name = "client_id", nullable = true)` sur `Vente`.
- **`Vente.nomClient` est CONSERVÉ** comme instantané dénormalisé (tickets,
  ventes anciennes, clients de passage sans fiche). FK **nullable** : une vente
  de passage reste valide sans client enregistré.
- À la sauvegarde : si `clientId` fourni → on charge le `Client`, on l'attache
  et on fixe `nomClient = client.getNom()` (instantané). Sinon `client = null`
  et `nomClient` reste le texte saisi.
- Rationale : nullable + conservation de `nomClient` = aucune migration
  destructive, rétro-compatibilité totale, tickets inchangés.

### Caisse (association rapide)
Le champ texte « Client » devient :
- un champ de **recherche** (autocomplete) interrogeant `/clients/api/recherche?q=`
  (JSON) ; sélectionner un client fixe `clientId` (caché) + `nomClient`.
- un bouton **« Nouveau client »** (création rapide) : fetch POST
  `/clients/api/creer` (nom + téléphone) → renvoie le client créé → fixe
  `clientId` + `nomClient`. Un seul enregistrement de vente ensuite.
- saisie libre toujours possible (dégradé) : `nomClient` sans `clientId`.

### Migration du `nomClient` existant
Composant de démarrage (`@EventListener(ContextRefreshedEvent)`), **idempotent,
réversible, non bloquant** :
- Ne traite que les ventes avec `client_id IS NULL` et `nomClient` non vide.
- Regroupe par nom normalisé (trim + espaces compactés + casse ignorée) ;
  réutilise un `Client` existant de même nom sinon en crée un ; relie la vente.
- Idempotent : une 2ᵉ exécution ne fait rien (client_id déjà posé).
- Réversible : n'ajoute que des lignes `clients` et pose des FK ; `nomClient`
  intact. Encadré par try/catch + logs — un échec n'empêche jamais le boot.
- Logique de normalisation/regroupement extraite en méthodes **pures testables**
  (pas de Mockito dispo dans le projet).

### Rôles / permissions
Nouvelles permissions `CLIENT_LIRE/CREER/MODIFIER/SUPPRIMER`.
- ADMIN : toutes.
- VENDEUR : `CLIENT_LIRE`, `CLIENT_CREER` (recherche + création rapide caisse).
- GESTIONNAIRE_STOCK : aucune.
Contrôleur : liste/recherche/détail + API = VENDEUR+ADMIN ; édition/suppression
= ADMIN. Entrée « Clients » dans la sidebar pour VENDEUR+ADMIN.

## Fichiers

**Ajout** : `model/Client`, `dto/ClientDto`, `repository/ClientRepository`,
`mapper/ClientMapper`, `service/ClientService`, `controller/ClientController`,
`views/clients/{liste,liste-content,form,form-content,detail,detail-content}.jsp`,
tests `ClientMapperTest`, `ClientMigrationTest`.

**Modif** : `model/Vente`, `dto/VenteDto`, `dto/VenteResponse`,
`service/VenteService`, `controller/VenteController`,
`views/ventes/form-content.jsp`, `views/ventes/liste-content.jsp`,
`config/RolePermissions`, `views/layout/sidebar.jsp`.

## Vérification

`sh ./mvnw package` (compile + tests surefire). Tests unitaires purs :
mapper round-trip, normalisation des noms, regroupement de migration.

## Limitations connues (assumées)

- **Migration unique** : elle ne s'exécute qu'une fois, quand l'annuaire est
  vide (données héritées). Les clients de passage saisis au fil de l'eau ne
  sont donc pas aspirés dans l'annuaire ; le libellé anonyme « Client de
  passage » est exclu.
- **Homonymes** : la migration regroupe par nom normalisé — deux personnes de
  même nom deviennent une seule fiche. Acceptable à l'échelle d'une boutique.
- **Renommer un client** ne met pas à jour l'instantané `nomClient` des ventes
  passées (intentionnel : le ticket garde le libellé du moment).
- **Suppression d'un client** : les ventes liées sont détachées (`client_id`
  → NULL) avant la suppression ; `nomClient` est conservé comme libellé.
- **Création rapide à la caisse** ne déduplique pas sur le nom (une fiche de
  même nom peut déjà exister) : choix assumé pour ne pas fusionner des
  homonymes à l'insu du vendeur.

## Revue (modèle distinct)

Revue indépendante par **sonnet** (implémenteur : opus) : verdict
*approve-with-fixes*, 0 critique. Les 3 constats « important » ont été
corrigés : (1) migration unique + exclusion du libellé anonyme, (2) détachement
des ventes avant suppression d'un client (plus de violation de FK), (3)
échappement (`fn:escapeXml`) des champs client dans les JSP (XSS stocké).

## Conflits probables avec #11 (restyle)
`views/layout/sidebar.jsp` (ajout entrée menu) et `views/ventes/*` (champ client)
sont les points de contact les plus probables.
