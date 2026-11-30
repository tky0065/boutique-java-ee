package com.enokdev.boutique.service;

import com.enokdev.boutique.model.LigneVente;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.Vente;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Agrégations du rapport de pilotage (issue #18 — F11) : chiffre d'affaires,
 * classement des meilleures ventes, détection des ruptures / produits sous seuil.
 * <p>
 * Méthodes pures (sans accès base) afin d'être testables unitairement et
 * déterministes. La marge (information réservée au Gérant) est calculée par
 * {@link MargeCalculator}. Les valeurs nulles sont traitées comme neutres
 * (zéro / absence) plutôt que de provoquer une erreur.
 */
public final class RapportCalculator {

    private RapportCalculator() {
    }

    /** Ligne du classement des meilleures ventes : nom du produit et quantité totale vendue. */
    public record TopVente(String nom, long quantite) {
    }

    /**
     * Chiffre d'affaires d'une période = somme des montants totaux des ventes.
     * Cohérent avec {@code SUM(v.montantTotal)} utilisé côté base.
     */
    public static BigDecimal chiffreAffaires(List<Vente> ventes) {
        if (ventes == null) {
            return BigDecimal.ZERO;
        }
        return ventes.stream()
                .map(v -> v != null && v.getMontantTotal() != null ? v.getMontantTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Classement des produits les plus vendus (quantités), agrégé par produit.
     * Tri déterministe : quantité décroissante, puis nom croissant en cas d'égalité.
     *
     * @param limit nombre maximum de lignes retournées ; {@code <= 0} signifie « toutes ».
     */
    public static List<TopVente> topVentes(List<Vente> ventes, int limit) {
        if (ventes == null) {
            return List.of();
        }
        // Agrégation par identité de produit (id) pour rester cohérent avec la
        // requête SQL qui groupe par p.id : deux produits homonymes restent distincts.
        // Repli sur le nom lorsque l'id est absent (produit non persisté).
        Map<Object, Long> quantitesParProduit = new LinkedHashMap<>();
        Map<Object, String> nomsParProduit = new LinkedHashMap<>();
        for (Vente vente : ventes) {
            if (vente == null || vente.getLignesVente() == null) {
                continue;
            }
            for (LigneVente ligne : vente.getLignesVente()) {
                Produit produit = ligne.getProduit();
                if (produit == null) {
                    continue;
                }
                String nom = produit.getNom() != null ? produit.getNom() : "Inconnu";
                Object cle = produit.getId() != null ? produit.getId() : "nom:" + nom;
                long quantite = ligne.getQuantite() != null ? ligne.getQuantite() : 0L;
                quantitesParProduit.merge(cle, quantite, Long::sum);
                nomsParProduit.putIfAbsent(cle, nom);
            }
        }

        List<TopVente> classement = new ArrayList<>();
        quantitesParProduit.forEach((cle, qte) -> classement.add(new TopVente(nomsParProduit.get(cle), qte)));
        classement.sort(Comparator.comparingLong(TopVente::quantite).reversed()
                .thenComparing(TopVente::nom));

        if (limit > 0 && classement.size() > limit) {
            return new ArrayList<>(classement.subList(0, limit));
        }
        return classement;
    }

    /** Produit en rupture de stock : quantité en stock égale à zéro. */
    public static boolean estEnRupture(Produit produit) {
        return produit != null
                && produit.getQuantiteStock() != null
                && produit.getQuantiteStock() == 0;
    }

    /**
     * Produit sous le seuil d'alerte (mais pas en rupture) : stock strictement
     * positif, seuil renseigné, stock inférieur ou égal au seuil.
     */
    public static boolean estSousSeuil(Produit produit) {
        return produit != null
                && produit.getQuantiteStock() != null
                && produit.getSeuilAlerte() != null
                && produit.getQuantiteStock() > 0
                && produit.getQuantiteStock() <= produit.getSeuilAlerte();
    }

    /** Sous-liste des produits en rupture de stock. */
    public static List<Produit> enRupture(List<Produit> produits) {
        if (produits == null) {
            return List.of();
        }
        List<Produit> resultat = new ArrayList<>();
        for (Produit p : produits) {
            if (estEnRupture(p)) {
                resultat.add(p);
            }
        }
        return resultat;
    }

    /** Sous-liste des produits sous le seuil d'alerte (hors ruptures). */
    public static List<Produit> sousSeuil(List<Produit> produits) {
        if (produits == null) {
            return List.of();
        }
        List<Produit> resultat = new ArrayList<>();
        for (Produit p : produits) {
            if (estSousSeuil(p)) {
                resultat.add(p);
            }
        }
        return resultat;
    }
}
