package com.enokdev.boutique.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Résultat d'une recherche SAV par numéro de série (issue #17 — F2).
 *
 * <p>Regroupe ce dont le service après-vente a besoin pour traiter une
 * réclamation : la facture (issue #6), la date de vente, le client (issue #7)
 * et l'état de la garantie calculé à partir de la date de vente et de la durée
 * de garantie du produit.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavResultatDto {

    /** Numéro de série recherché (tel qu'enregistré sur la ligne). */
    private String numeroSerie;

    /** Identifiant technique de la vente (lien vers le détail). */
    private Long venteId;
    /** Numéro de facture FAC-AAAA-NNNNN (issue #6) ; null pour une vente ancienne. */
    private String numeroFacture;
    /** Date de vente formatée (dd/MM/yyyy HH:mm). */
    private String dateVenteFormatted;

    /** Nom du client (instantané de la vente). */
    private String nomClient;
    /** Téléphone du client enregistré, le cas échéant. */
    private String clientTelephone;

    /** Produit concerné. */
    private String produitNom;
    private BigDecimal prixUnitaire;

    /** Durée de garantie du produit, en mois (null / 0 = pas de garantie). */
    private Integer dureeGarantieMois;
    /** Vrai si le produit porte une garantie. */
    private boolean aGarantie;
    /** Date d'expiration de la garantie formatée (vide si pas de garantie). */
    private String dateExpirationFormatted;
    /** Vrai si l'unité est encore sous garantie à la date de la recherche. */
    private boolean sousGarantie;
}
