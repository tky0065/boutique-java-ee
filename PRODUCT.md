# Product

<!-- impeccable:product-schema 1 -->

> Note de provenance : ce fichier a été rédigé par un agent autonome (exécution
> `/gii-frontier`, issue #3) à partir des preuves du dépôt, sans entretien
> utilisateur interactif. Les faits ci-dessous sont **inférés du code et de
> l'issue** ; à confirmer lors d'un futur `/impeccable init`.

## Platform

web

## Users

Personnel d'une boutique de commerce de détail en zone UEMOA (monnaie XOF /
FCFA). Trois rôles confirmés dans le code (`RolePermissions`, `sidebar.jsp`) :

- **VENDEUR** — enregistre les ventes au comptoir.
- **GESTIONNAIRE_STOCK** — gère produits, livraisons et alertes de stock.
- **ADMIN** — accès complet : utilisateurs, rapports, tout le reste.

Situation d'usage : poste de travail en boutique, en journée, pour des tâches
répétées et rapides (vente, saisie de stock, consultation de rapports).

## Product Purpose

« Gestion Boutique » est une application de gestion de boutique : point de
vente, inventaire des produits, livraisons, historique des opérations, alertes
de stock et rapports. Elle existe pour tenir la comptabilité commerciale
quotidienne d'un petit commerce de détail. Le succès = saisir une vente ou
retrouver une information de stock sans friction.

## Operating Context

Spring WebMVC (Java 21), vues JSP rendues côté serveur, Bootstrap 5.3, packaging
WAR. Persistance Hibernate/JPA. Interface entièrement en **français**. Montants
exprimés en **XOF (FCFA), sans décimales**.

## Capabilities and Constraints

- Tableau de bord, ventes, produits, livraisons, historique, alertes de stock,
  rapports, gestion des utilisateurs, profil, authentification.
- Contrainte durable : rester en **JSP + Bootstrap 5 rendu serveur** (pas de
  SPA). Pas de dépendance CDN pour les ressources critiques (Bootstrap et icônes
  sont servis localement depuis `/resources`).
- Terminologie : Vente, Produit, Livraison, Alerte, Utilisateur, Rôle.

## Brand Commitments

- Nom du produit : **Gestion Boutique**.
- Logo/marque existant : `resources/images/NavLogo.png`, `shop.png`, et l'icône
  Bootstrap `bi-shop`.
- Langue : français. Devise : XOF / FCFA sans décimales.

## Evidence on Hand

Code source réel (contrôleurs, modèles, vues JSP). Aucune donnée client,
tarif public, témoignage ou benchmark réel n'existe — ne pas en fabriquer.

## Product Principles

1. La tâche d'abord : l'outil doit être lisible et rapide pour un usage répété.
2. Sobriété professionnelle : un commerce fait confiance à un outil clair, pas
   tape-à-l'œil.
3. Cohérence : un seul système visuel, décliné sur chaque écran (issue U2).
4. Rôles : l'interface montre à chacun ce qu'il peut faire, et rien de plus.

## Accessibility & Inclusion

Interface française, contrastes de texte conformes WCAG AA (≥ 4.5:1 pour le
texte courant). Navigation clavier et focus visibles préservés.
