package com.enokdev.boutique.service;

import com.enokdev.boutique.model.LigneVente;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.Vente;

import java.math.BigDecimal;
import java.util.List;

/**
 * Calcul de la marge = prix de vente - coût d'achat (prixAchat du produit).
 * <p>
 * Issue #4 — F1 Coût d'achat & marge. Méthodes pures (sans accès base) afin
 * d'être testables unitairement et réutilisables (marge par vente et par période).
 * Un coût d'achat inconnu (null) est traité comme zéro.
 */
public final class MargeCalculator {

    private MargeCalculator() {
    }

    private static BigDecimal nz(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /** Marge unitaire = prix de vente - coût d'achat. */
    public static BigDecimal margeUnitaire(BigDecimal prixVente, BigDecimal prixAchat) {
        return nz(prixVente).subtract(nz(prixAchat));
    }

    /** Marge d'une ligne = (prix de vente - coût d'achat) * quantité. */
    public static BigDecimal margeLigne(BigDecimal prixVente, BigDecimal prixAchat, int quantite) {
        return margeUnitaire(prixVente, prixAchat).multiply(BigDecimal.valueOf(quantite));
    }

    /** Marge d'une vente = somme des marges de ses lignes. */
    public static BigDecimal margeVente(Vente vente) {
        if (vente == null || vente.getLignesVente() == null) {
            return BigDecimal.ZERO;
        }
        return vente.getLignesVente().stream()
                .map(MargeCalculator::margeLigne)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Marge d'une période = somme des marges des ventes. */
    public static BigDecimal margePeriode(List<Vente> ventes) {
        if (ventes == null) {
            return BigDecimal.ZERO;
        }
        return ventes.stream()
                .map(MargeCalculator::margeVente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal margeLigne(LigneVente ligne) {
        Produit produit = ligne.getProduit();
        BigDecimal prixAchat = produit != null ? produit.getPrixAchat() : null;
        int quantite = ligne.getQuantite() != null ? ligne.getQuantite() : 0;
        return margeLigne(ligne.getPrixUnitaire(), prixAchat, quantite);
    }
}
