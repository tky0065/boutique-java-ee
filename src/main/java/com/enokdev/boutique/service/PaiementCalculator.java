package com.enokdev.boutique.service;

import com.enokdev.boutique.model.StatutVente;
import com.enokdev.boutique.model.Vente;

import java.math.BigDecimal;
import java.util.Collection;

/**
 * Logique pure des paiements et créances (issue #15 — F8).
 *
 * <p>Méthodes sans accès base (comme {@link MargeCalculator}) afin d'être
 * testables unitairement : reste dû, statut de vente et agrégation des créances.
 * Argent en {@link BigDecimal}, XOF sans décimale ; un montant {@code null}
 * (notamment un montant payé absent) est traité comme zéro.</p>
 */
public final class PaiementCalculator {

    private PaiementCalculator() {
    }

    private static BigDecimal nz(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /**
     * Reste dû = montant total − montant payé, borné à zéro (jamais négatif,
     * même en cas de sur-paiement). Null-safe.
     */
    public static BigDecimal resteDu(BigDecimal total, BigDecimal paye) {
        BigDecimal reste = nz(total).subtract(nz(paye));
        return reste.signum() < 0 ? BigDecimal.ZERO : reste;
    }

    /**
     * Statut de règlement déduit du total et du montant payé :
     * aucun versement → {@link StatutVente#CREDIT} ; total nul ou payé ≥ total
     * → {@link StatutVente#PAYEE} ; sinon {@link StatutVente#PARTIELLE}.
     */
    public static StatutVente statut(BigDecimal total, BigDecimal paye) {
        BigDecimal t = nz(total);
        BigDecimal p = nz(paye);
        if (t.signum() <= 0) {
            // Rien à devoir : une vente de total nul est soldée d'office.
            return StatutVente.PAYEE;
        }
        if (p.signum() <= 0) {
            return StatutVente.CREDIT;
        }
        if (p.compareTo(t) >= 0) {
            return StatutVente.PAYEE;
        }
        return StatutVente.PARTIELLE;
    }

    /** Reste dû d'une vente (à partir de son total et de son montant payé). */
    public static BigDecimal resteDuVente(Vente vente) {
        if (vente == null) {
            return BigDecimal.ZERO;
        }
        return resteDu(vente.getMontantTotal(), vente.getMontantPaye());
    }

    /** Créance = somme des restes dus d'un ensemble de ventes. */
    public static BigDecimal creance(Collection<Vente> ventes) {
        if (ventes == null) {
            return BigDecimal.ZERO;
        }
        return ventes.stream()
                .map(PaiementCalculator::resteDuVente)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
