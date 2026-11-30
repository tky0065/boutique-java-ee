package com.enokdev.boutique.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Projection d'affichage d'un devis (issue #16 — F10) : liste, détail et
 * impression. Porte le statut <em>effectif</em> (en cours / transformé /
 * expiré), calculé à la lecture par {@code DevisService}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevisResponse {
    private Long id;
    /** Référence lisible du devis, dérivée de l'identifiant (ex. DEV-12). */
    private String reference;
    private LocalDateTime dateDevis;
    private String dateDevisFormatted;
    private LocalDate dateExpiration;
    private String dateExpirationFormatted;
    private String nomClient;
    private Long clientId;
    private String clientTelephone;
    private BigDecimal montantTotal;
    private String utilisateurNomComplet;

    /** Statut effectif (nom technique : EN_COURS / TRANSFORME / EXPIRE). */
    private String statut;
    private String statutLibelle;

    /** Renseignés uniquement pour un devis transformé. */
    private String numeroFacture;
    private Long venteId;

    @Builder.Default
    private List<LigneDevisDto> lignesDevis = new ArrayList<>();
}
