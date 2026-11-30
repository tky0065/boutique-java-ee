# Glossaire métier — Boutique

Vocabulaire partagé du domaine (contexte unique). Voir aussi `docs/adr/`.

## Paiements & créances (issue #15 — F8)

- **Paiement** — Un versement encaissé pour une vente : un montant, une date,
  un moyen de paiement et une référence facultative. Une vente peut recevoir
  plusieurs paiements jusqu'à être soldée. Entité `Paiement`.

- **Moyen de paiement** — Canal d'un paiement : **espèces** ou mobile money
  (**Orange Money**, **Moov Money**, **Wave**, **Sank Money**). Pour le mobile
  money, une **référence** de transaction peut être saisie manuellement. Enum
  `MoyenPaiement`.

- **Versement** — Synonyme usuel de *paiement* dans le contexte d'une vente à
  crédit : chaque encaissement partiel qui réduit le reste dû.

- **Statut de vente** — État de règlement d'une vente, déduit du total et du
  montant payé (enum `StatutVente`) :
  - **Payée** — reste dû nul (payée intégralement).
  - **Partielle** — au moins un versement, mais un reste dû subsiste.
  - **Crédit** — aucun versement (vente entièrement à crédit).

- **Reste dû** — Montant encore à payer sur une vente : `montant total −
  montant payé` (jamais négatif). Calculé par `PaiementCalculator`.

- **Créance** — Dette d'un client envers la boutique : somme des **restes dus**
  de ses ventes non soldées. Base du suivi de recouvrement (F9).

## Clients & ventes (rappels, issue #7)

- **Client de passage** — Vente sans fiche client rattachée ; `nomClient` libre,
  libellé par défaut « Client de passage ». N'entre pas dans l'annuaire.
- **Instantané `nomClient`** — Nom du client figé au moment de la vente,
  conservé même après rattachement à une fiche `Client` (tickets, historique).
