# ADR 0002 — Étiquettes code-barres : symbologie Code 128 dérivée de l'identifiant produit

- Statut : Accepté
- Date : 2026-11-30
- Issue : [#5 — F3 — Étiquettes code-barres / prix imprimables](https://github.com/tky0065/boutique-java-ee/issues/5)

## Contexte

La boutique doit imprimer des étiquettes de rayon comportant un code-barres, le
nom du produit et son prix, pour permettre le scan en caisse (prépare l'issue
F5) et l'affichage des prix. L'entité `Produit` ne possède aujourd'hui qu'un
identifiant technique (`id` auto-généré), un `nom`, un `prixUnitaire`, etc. ;
aucun champ EAN / code-barres n'existe. La génération PDF existe déjà dans le
projet via **iText 5** (`com.itextpdf:itextpdf:5.5.13.3`, utilisé par les
rapports), et iText 5 embarque sa propre bibliothèque de codes-barres.

## Décision

- **Symbologie : Code 128** (`com.itextpdf.text.pdf.Barcode128`). Elle encode
  des valeurs de longueur variable sans contrainte de chiffre de contrôle ni de
  longueur fixe (contrairement à l'EAN-13 qui exige 13 chiffres et une clé de
  contrôle), ce qui permet d'encoder directement l'identifiant du produit. Code
  128 est lu par tous les lecteurs de caisse courants.
- **Valeur encodée : l'identifiant du produit** (`Produit.id`), sous forme de
  chaîne. Scanné, le lecteur se comporte comme un clavier et saisit cette valeur
  telle quelle dans le champ de recherche (issue F5 : recherche par
  identifiant). **Aucun nouveau champ n'est ajouté en base** : le code-barres est
  dérivé d'une donnée existante.
- **Réutilisation d'iText 5** : aucune nouvelle dépendance (pas de ZXing). Les
  images de codes-barres sont rendues via `Barcode128.createImageWithBarcode`.
- **Mise en page** : grille A4 de 3 colonnes (≈ 24 étiquettes par page), chaque
  étiquette = nom (tronqué) + code-barres avec valeur lisible + prix en FCFA
  (XOF, sans décimale). Débordement automatique sur plusieurs pages.
- **Sélection** : écran listant les produits avec case à cocher et quantité
  d'exemplaires (bornée 1–100 pour éviter des PDF démesurés). Accès réservé au
  Gérant (ADMIN) et au Gestionnaire de stock, comme la gestion des produits.

## Conséquences

- Positif : aucune migration de schéma, aucune dépendance supplémentaire,
  réutilisation de la pile PDF existante, code-barres toujours cohérent avec
  l'identifiant recherché en caisse.
- Limite : si un véritable code EAN fournisseur devait être imprimé un jour, il
  faudrait ajouter un champ dédié à `Produit` et une nouvelle décision ; le choix
  actuel couvre le périmètre de l'issue (scan interne vers la recherche).
- Vérification : le scan physique d'une étiquette imprimée ne peut pas être
  automatisé dans la CI. Les tests vérifient la valeur encodée (= id),
  l'acceptation de la valeur par Code 128, et la production d'un PDF valide et
  multi-pages ; le scan réel reste un test manuel documenté.
