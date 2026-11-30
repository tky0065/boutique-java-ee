package com.enokdev.boutique.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Total encaissé pour un moyen de paiement donné dans la clôture de caisse
 * journalière (rapport Z) — issue #21 (F12).
 *
 * <p>Une ligne par {@link com.enokdev.boutique.model.MoyenPaiement}, y compris
 * à zéro, afin que le rapport du soir soit complet et prévisible. {@code moyen}
 * porte le nom technique de l'énum ; {@code libelle} le libellé affichable.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EncaissementMoyenDto {
    private String moyen;
    private String libelle;
    private BigDecimal montant;
}
