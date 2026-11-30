# 3. Changement rapide de vendeur par code PIN

Date : 2026-11-30

## Statut

Accepté

## Contexte

Sur un poste de caisse partagé (mono-poste), plusieurs vendeurs se relaient. Se
déconnecter puis retaper identifiant + mot de passe à chaque relève est lent. Il
faut une bascule rapide du vendeur actif tout en garantissant que chaque vente
est attribuée au bon vendeur (issue #8 — F13, optionnel).

## Décision

- Chaque utilisateur peut définir un **code PIN** optionnel de 4 à 6 chiffres,
  en plus de son mot de passe. Le PIN est stocké **haché** (BCrypt, la même
  primitive que le mot de passe), dans une colonne `pin_hash` (nullable) de la
  table `utilisateurs`, créée automatiquement par l'auto-DDL Hibernate. Le PIN
  n'est jamais stocké ni transmis en clair, ni exposé dans `UtilisateurDto`.
- Le PIN se définit depuis le profil de l'utilisateur, après saisie du mot de
  passe courant (autorisation).
- Depuis l'écran de vente, un vendeur reprend la caisse en saisissant son seul
  PIN (`POST /ventes/switch-vendeur`). La session est réétablie sur son compte
  (attributs `utilisateur`, `userId`, `userRole`), via un utilitaire commun à la
  connexion initiale. Comme l'attribution des ventes lit `session.userId`, les
  ventes créées ensuite lui sont attribuées.
- La résolution par PIN parcourt les utilisateurs ayant un PIN et compare le PIN
  saisi à chaque hachage. Un PIN sans correspondance est rejeté ; un PIN
  **ambigu** (partagé par deux utilisateurs) est rejeté plutôt que de risquer une
  mauvaise attribution.
- L'endpoint de bascule est hors `/auth` : l'intercepteur d'authentification
  impose donc une session déjà ouverte pour l'appeler (on reprend une caisse
  déjà ouverte, on n'ouvre pas une première session par PIN).

## Conséquences

- Pas d'unicité garantie des PIN (le hachage avec sel empêche une requête par
  hachage) ; la détection d'ambiguïté à la volée couvre le cas des collisions,
  acceptable pour un déploiement mono-poste à faible nombre d'utilisateurs.
- Un PIN court est moins robuste qu'un mot de passe : il n'autorise que la
  bascule de caisse, jamais l'ouverture d'une session depuis l'écran de
  connexion. Le mot de passe reste requis pour se connecter et pour définir ou
  retirer le PIN.
