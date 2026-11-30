# Guide de démarrage — Boutique

Bienvenue ! Ce guide vous accompagne pour vos tout premiers pas avec le logiciel
de gestion de la boutique. En quelques minutes, vous saurez créer un produit,
enregistrer une vente, imprimer une facture et sauvegarder vos données.

---

## 1. Se connecter

Ouvrez l'application dans votre navigateur (par défaut
<http://localhost:8080>). Saisissez votre **identifiant** et votre **mot de
passe**, puis cliquez sur **Se connecter**.

> **Astuce — découvrir avec des données d'exemple :** sur une installation
> neuve, vous pouvez charger un jeu de **données de démonstration** (produits,
> clients, ventes et livraisons déjà saisis) pour explorer l'application sans
> rien préparer. Voir la section [Données de démonstration](#6-donnees-de-demonstration-optionnel).
> Le compte de démonstration est alors `identifiant : demo` / `mot de passe : demo`.
>
> ⚠️ **Sécurité :** le compte `demo` est un **administrateur** dont le mot de
> passe est public. Il est réservé à la découverte. **Avant toute utilisation
> réelle**, créez votre propre compte (page **Inscription**), connectez-vous
> avec, puis désactivez les données de démo (section 6) pour supprimer le compte
> `demo`.

---

## 2. Créer un produit

1. Dans le menu, ouvrez **Produits**.
2. Cliquez sur **Nouveau Produit**.
3. Renseignez :
   - le **nom** (ex. « Riz parfumé 25 kg ») ;
   - la **description** ;
   - le **prix de vente** unitaire, en francs CFA (FCFA), sans décimales ;
   - le **prix d'achat** (il sert au calcul de votre marge) ;
   - la **quantité en stock** ;
   - le **seuil d'alerte** (vous serez prévenu quand le stock passe en dessous).
4. Cliquez sur **Enregistrer**.

Le produit apparaît désormais dans la liste et devient disponible à la caisse.

> **Réassort :** pour augmenter un stock à la réception de marchandise, utilisez
> le menu **Livraisons** → **Nouvelle livraison**. Le prix d'achat saisi met à
> jour la marge de vos produits.

---

## 3. Faire une vente

1. Dans le menu, ouvrez **Ventes** → **Nouvelle Vente**.
2. (Facultatif) Sélectionnez un **client** enregistré, ou laissez
   « Client de passage ».
3. Ajoutez une ou plusieurs **lignes** : choisissez un produit et saisissez la
   **quantité**. Le montant se calcule automatiquement.
4. Vérifiez le **montant total**, puis **enregistrez** la vente.

Le stock des produits vendus est automatiquement diminué.

---

## 4. Imprimer une facture / un ticket

Juste après avoir enregistré une vente (ou depuis le **détail** d'une vente dans
la liste), cliquez sur **Imprimer Ticket**. La fenêtre d'impression de votre
navigateur s'ouvre : choisissez votre imprimante, ou « Enregistrer en PDF » pour
garder une copie numérique.

> Les **livraisons** disposent aussi d'un bon imprimable depuis leur page de
> détail.

---

## 5. Faire une sauvegarde

Toutes vos données (produits, ventes, clients, livraisons) sont stockées dans un
**unique fichier** de base de données H2 : `boutique.mv.db`.

**Sauvegarder = copier ce fichier** à l'arrêt de l'application :

1. **Fermez l'application** (arrêtez le serveur) pour garantir une copie
   cohérente.
2. Repérez le fichier `boutique.mv.db`. Par défaut il se trouve dans le
   sous-dossier `data/` du répertoire de travail de l'application. Son
   emplacement peut être fixé explicitement via la variable `BOUTIQUE_DB_URL`
   (recommandé en production : un chemin absolu).
3. **Copiez** `boutique.mv.db` sur une clé USB, un disque externe ou un espace
   en ligne. Nommez la copie avec la date (ex. `boutique-2026-11-30.mv.db`).

Pour **restaurer** : application fermée, remettez le fichier copié à son
emplacement d'origine sous le nom `boutique.mv.db`.

> Prenez l'habitude d'une sauvegarde régulière (chaque jour ou chaque semaine
> selon votre activité).

---

## 6. Données de démonstration (optionnel)

Pour découvrir l'application avec des données déjà remplies, activez le jeu de
**démonstration**. Il est **désactivé par défaut** et se pilote par la variable
d'environnement `BOUTIQUE_DEMO_DATA` :

| Valeur de `BOUTIQUE_DEMO_DATA` | Effet au démarrage |
| --- | --- |
| `true` (ou `1`, `oui`, `on`) | **Charge** les données de démo si elles ne sont pas déjà là. |
| non définie / `false` (défaut) | **Efface** les données de démo si elles sont présentes. |

**Exemples (à définir avant de démarrer l'application) :**

```bash
# Activer la démonstration
export BOUTIQUE_DEMO_DATA=true

# La désactiver et nettoyer la base
export BOUTIQUE_DEMO_DATA=false   # ou simplement ne pas définir la variable
```

Sous Windows (invite de commandes) :

```bat
set BOUTIQUE_DEMO_DATA=true
```

**Important :** le jeu de démonstration se charge et s'efface de façon
**propre** et **ciblée** — seules les lignes de démonstration sont supprimées,
jamais les vraies données que vous auriez saisies. Avant une mise en production,
mettez `BOUTIQUE_DEMO_DATA` sur `false` (ou supprimez la variable) puis
redémarrez : la base est nettoyée de toute donnée d'exemple.

⚠️ **Compte `demo` à supprimer avant production.** Le compte de démonstration
est un **administrateur** au mot de passe public. Créez d'abord votre propre
compte (page **Inscription**), puis désactivez la démo pour le retirer.

> **Cas particulier — vraies données saisies avec le compte `demo` :** si vous
> avez saisi de vraies ventes/livraisons en étant connecté au compte `demo`, ou
> vendu un produit de démo dans une vraie vente, ces lignes de démo encore
> utilisées **sont conservées** (pour ne pas détruire vos vraies données), et un
> avertissement est journalisé. Supprimez d'abord ces vraies opérations, puis
> redémarrez avec `BOUTIQUE_DEMO_DATA=false` pour terminer le nettoyage.

---

## Besoin d'aide ?

- **Tableau de bord** : vue d'ensemble de votre activité (ventes du jour,
  alertes de stock…).
- **Alertes** : produits dont le stock est passé sous le seuil d'alerte.
- **Rapports** : chiffre d'affaires et marge par période.

Bonne gestion !