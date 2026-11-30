# Boutique

Logiciel unique de facturation et de gestion de stock pour une boutique d'électroménager et d'équipements solaires. Mono-poste, hors-ligne, en français.

## Catalogue & stock

**Produit** :
Article vendu par la boutique (électroménager ou équipement solaire). Porte un prix de vente, un coût d'achat, une quantité en stock et un seuil d'alerte.
_Avoid_: Article, item

**Prix de vente** :
Montant facturé au client pour une unité de produit.
_Avoid_: Prix unitaire (ambigu avec le coût)

**Coût d'achat** :
Montant payé au fournisseur pour une unité de produit. Sert au calcul de la marge. Visible du Gérant uniquement.
_Avoid_: Prix d'achat, PA

**Marge** :
Différence entre le prix de vente et le coût d'achat, sur une vente ou une période.

**Seuil d'alerte** :
Quantité en stock en dessous de laquelle le produit est signalé comme bientôt en rupture.
_Avoid_: Stock minimum

**Alerte de stock** :
Signalement d'un produit dont la quantité est passée sous son seuil d'alerte.

**Livraison** :
Entrée de stock en provenance d'un fournisseur. Augmente la quantité en stock des produits reçus.
_Avoid_: Approvisionnement, réception

## Vente & facturation

**Vente** :
Enregistrement d'une transaction de sortie de produits vers un client. Diminue le stock.
_Avoid_: Transaction

**Facture** :
Document officiel d'une vente remis au client, identifié par un numéro de facture sans rupture.
_Avoid_: Reçu, bon

**Numéro de facture** :
Identifiant continu et sans trou d'une facture, au format `FAC-AAAA-NNNNN`, avec compteur remis à zéro chaque année. Distinct de l'identifiant technique de la vente.

**Devis** :
Proposition de prix remise au client avant la vente, sans effet sur le stock ni sur la comptabilité tant qu'elle n'est pas transformée en facture.
_Avoid_: Proforma, estimation

**Ligne de vente** :
Un produit, sa quantité et son prix au sein d'une vente. Porte les numéros de série des unités vendues le cas échéant.

## Client, paiement & crédit

**Client** :
Personne qui achète à la boutique. Référencée par nom et téléphone ; peut avoir des créances.
_Avoid_: Acheteur, compte

**Paiement** :
Versement reçu d'un client pour une vente, à la vente ou plus tard. Porte un montant, une date et un moyen de paiement.
_Avoid_: Encaissement, règlement

**Moyen de paiement** :
Canal d'un paiement : espèces, ou mobile money (Orange Money, Moov Money, Wave, Sank Money) avec une référence de transaction. Enregistré manuellement, sans intégration automatique.

**Statut de vente** :
État de règlement d'une vente : _Payée_ (soldée), _Partielle_ (payée en partie), ou _Crédit_ (rien ou presque payé, reste dû).

**Créance** :
Reste dû par un client = montant total de ses ventes moins les paiements reçus.
_Avoid_: Dette, impayé, crédit (le crédit est un statut, la créance est le montant)

## Service après-vente

**Numéro de série** :
Identifiant unique d'une unité physique d'un produit, saisi au moment de la vente sur la ligne de vente. Permet de retrouver une vente pour une réclamation.

**Garantie** :
Période pendant laquelle une unité vendue peut être prise en charge au titre du SAV, définie par une durée (en mois) propre au produit et courant à partir de la date de vente.

## Utilisateurs

**Gérant** :
Rôle disposant de l'accès total, y compris les coûts d'achat, les marges, les rapports et les suppressions. Correspond au rôle technique `ADMIN`.
_Avoid_: Administrateur, patron

**Gestionnaire de stock** :
Rôle gérant les produits et les livraisons, sans accès aux coûts ni aux marges.

**Vendeur** :
Rôle réalisant les ventes et les encaissements, sans accès aux coûts ni aux marges.

**Code PIN** :
Code court (4 à 6 chiffres) propre à un utilisateur, stocké haché, permettant de reprendre rapidement la caisse (changement de vendeur actif) sans retaper identifiant et mot de passe. Optionnel ; distinct du mot de passe.
_Avoid_: Code secret, mot de passe court
