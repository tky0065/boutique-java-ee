package com.enokdev.boutique.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Représentation d'un {@link com.enokdev.boutique.model.Paiement} pour l'affichage
 * (historique des versements d'une vente) — issue #15 (F8).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaiementDto {
    private Long id;
    private BigDecimal montant;
    private String datePaiementFormatted;
    /** Nom technique du moyen (ex. ORANGE_MONEY). */
    private String moyenPaiement;
    /** Libellé affichable (ex. « Orange Money »). */
    private String moyenPaiementLibelle;
    private String reference;
}
