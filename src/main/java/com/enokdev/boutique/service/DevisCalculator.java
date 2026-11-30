package com.enokdev.boutique.service;

import com.enokdev.boutique.model.StatutDevis;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Logique pure du devis (issue #16 — F10), sans accès base, à l'image de
 * {@link PaiementCalculator} / {@link MargeCalculator} : montant d'une ligne,
 * total d'un devis et statut effectif (dérivation de l'expiration). Testable
 * unitairement et de façon déterministe.
 *
 * <p>Argent en {@link BigDecimal}, XOF sans décimale ; un montant {@code null}
 * est traité comme zéro et une quantité {@code null} comme zéro.</p>
 */
public final class DevisCalculator {

    private DevisCalculator() {
    }

    private static BigDecimal nz(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /** Montant d'une ligne = prix unitaire × quantité. Null-safe. */
    public static BigDecimal montantLigne(BigDecimal prixUnitaire, Integer quantite) {
        int q = quantite != null ? quantite : 0;
        return nz(prixUnitaire).multiply(BigDecimal.valueOf(q));
    }

    /**
     * Statut <em>effectif</em> d'un devis à partir de son statut stocké, de sa
     * date d'expiration et de la date du jour.
     *
     * <ul>
     *   <li>un devis {@link StatutDevis#TRANSFORME} le reste définitivement,
     *       même si sa date d'expiration est dépassée ;</li>
     *   <li>un devis {@link StatutDevis#EN_COURS} dont l'expiration est
     *       <em>strictement antérieure</em> à aujourd'hui devient
     *       {@link StatutDevis#EXPIRE} (le jour même de l'échéance, il reste
     *       valable) ;</li>
     *   <li>sinon il est {@link StatutDevis#EN_COURS}.</li>
     * </ul>
     *
     * @param statutStocke statut persisté ({@code EN_COURS} ou {@code TRANSFORME})
     * @param dateExpiration date de validité ({@code null} = sans échéance)
     * @param aujourdhui date de référence (injectée pour la testabilité)
     */
    public static StatutDevis statutEffectif(StatutDevis statutStocke,
                                             LocalDate dateExpiration,
                                             LocalDate aujourdhui) {
        if (statutStocke == StatutDevis.TRANSFORME) {
            return StatutDevis.TRANSFORME;
        }
        if (dateExpiration != null && aujourdhui != null
                && dateExpiration.isBefore(aujourdhui)) {
            return StatutDevis.EXPIRE;
        }
        return StatutDevis.EN_COURS;
    }

    /**
     * Un devis est transformable s'il n'est pas déjà transformé. Un devis
     * expiré reste transformable (le gérant peut honorer une offre échue) ;
     * seule une double transformation est interdite — elle décrémenterait le
     * stock et consommerait un numéro de facture deux fois.
     */
    public static boolean estTransformable(StatutDevis statutStocke) {
        return statutStocke != StatutDevis.TRANSFORME;
    }
}
