package com.enokdev.boutique.service;

import java.time.LocalDateTime;

/**
 * Logique pure de la garantie (issue #17 — F2 SAV).
 *
 * <p>La garantie court à partir de la {@code date de vente} pour une durée (en
 * mois) propre au produit ({@code Produit.dureeGarantieMois}). Comme
 * {@link MargeCalculator} et {@link PaiementCalculator}, ces méthodes n'accèdent
 * pas à la base : elles sont testables unitairement de façon déterministe en
 * fournissant une date de référence « maintenant ».</p>
 *
 * <p>Convention de bord : la garantie est valide tant que l'instant courant est
 * <em>strictement antérieur</em> à la date d'expiration
 * ({@code dateVente + dureeGarantieMois}). À l'instant exact de l'expiration,
 * la garantie est considérée <em>échue</em>.</p>
 *
 * <p>Une durée nulle ou {@code <= 0} signifie « pas de garantie » : aucune date
 * d'expiration, jamais sous garantie.</p>
 */
public final class GarantieCalculator {

    private GarantieCalculator() {
    }

    /** Vrai si le produit porte une garantie (durée renseignée et strictement positive). */
    public static boolean aUneGarantie(Integer dureeGarantieMois) {
        return dureeGarantieMois != null && dureeGarantieMois > 0;
    }

    /**
     * Date d'expiration de la garantie = {@code dateVente + dureeGarantieMois}.
     *
     * @return la date d'expiration, ou {@code null} si le produit n'a pas de
     *         garantie ou si la date de vente est inconnue.
     */
    public static LocalDateTime dateExpiration(LocalDateTime dateVente, Integer dureeGarantieMois) {
        if (dateVente == null || !aUneGarantie(dureeGarantieMois)) {
            return null;
        }
        return dateVente.plusMonths(dureeGarantieMois);
    }

    /**
     * Indique si une unité vendue est encore sous garantie à l'instant
     * {@code maintenant}.
     *
     * <p>Faux si le produit n'a pas de garantie. Sinon, vrai tant que
     * {@code maintenant} est strictement avant la date d'expiration.</p>
     */
    public static boolean estSousGarantie(LocalDateTime dateVente, Integer dureeGarantieMois,
                                          LocalDateTime maintenant) {
        LocalDateTime expiration = dateExpiration(dateVente, dureeGarantieMois);
        if (expiration == null || maintenant == null) {
            return false;
        }
        return maintenant.isBefore(expiration);
    }
}
