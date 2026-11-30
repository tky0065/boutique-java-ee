---
version: 1
slug: "src-main-webapp-views-auth-login-jsp"
primary_target: "src/main/webapp/views/auth/login.jsp"
related_targets: ["src/main/webapp/views/layout/base.jsp"]
---

Scope : système de design global (tokens + composants de base + shell de
l'application) et refonte de l'écran de connexion comme vitrine. Mode visiteur :
**Operate** (outil de travail). U2 déclinera le système sur chaque page.

Audience / tâche : personnel de boutique (vendeur, gestionnaire de stock, admin)
qui exécute des tâches répétées et rapides. Action vitrine : se connecter.
Contenu : marque « Gestion Boutique ». Contraintes : JSP + Bootstrap 5 rendu
serveur, français, XOF sans décimales, ressources servies localement.

## Direction contract

THESIS : « Le comptoir » — un registre de commerce clair et digne de confiance.
La page refuse le gabarit admin générique (indigo SB-Admin, cartes-icônes
identiques, dégradés criards) ; elle lit comme un outil de métier sobre où
chaque zone a un rôle évident.

OWN-WORLD : fond papier chaud très clair (#f6f8f6) ; encre ardoise verdie
(#1b2a26) ; une couleur de marque unique, un **vert comptoir** profond
(#0b6e50 / échelle emerald-teal) qui porte le rail de navigation actif, les
actions primaires, les liens et le panneau de marque ; neutres chauds pour
bordures et surfaces ; couleurs d'état distinctes (succès vert sauge, avertis-
sement ambre #b4760a, danger brique #c23b2e, info bleu-pétrole). Typo : pile
sans-serif humaniste système (workhorse UI, pas de face d'affichage costumée).
Rayons doux (6/10/16px), ombres à offset + flou doux. Densité confortable et
scannable.

STORY : le visiteur comprend immédiatement qu'il s'agit de l'outil de gestion de
sa boutique, saisit ses identifiants sans hésiter et entre. Dans le shell, il
sait où tout se trouve avant de remarquer le style.

FIRST VIEWPORT (connexion) : écran scindé en deux. À gauche, un panneau de
marque vert comptoir pleine hauteur : marque « Gestion Boutique » avec l'icône
boutique, une phrase d'accroche sobre, un motif discret. À droite, sur fond
papier, une carte de connexion centrée : titre « Connexion », champ Identifiant
puis Mot de passe (icône en préfixe), bouton primaire « Se connecter » pleine
largeur, lien secondaire « Créer un compte ». En mobile, les deux empilent : le
panneau de marque devient un bandeau compact en haut.

FORM : écran de connexion scindé marque/formulaire (split auth), position 1 de
ma liste pour une vitrine d'authentification Operate. seed: none (unavailable)

SIGNATURE MOVE : un rail vertical de marque sur l'élément de navigation actif de
la barre latérale (indicateur plein + fond teinté marque), repris en fine touche
sur les champs en focus et le lift discret des cartes au survol. Une seule
famille de mouvement, pas d'effets éparpillés.

FINISH : unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
