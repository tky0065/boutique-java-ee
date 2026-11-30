package com.enokdev.boutique.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VenteResponse {
    private Long id;
    /** Numéro de facture FAC-AAAA-NNNNN (issue #6 — F4) ; null pour les ventes anciennes. */
    private String numeroFacture;
    private LocalDateTime dateVente;
    private String dateVenteFormatted;
    private BigDecimal montantTotal;
    private Long utilisateurId;
    private String nomClient;
    /** Client enregistré rattaché (optionnel) — issue #7 F7. */
    private Long clientId;
    private String clientTelephone;
    private String utilisateurNomComplet;

    /** Règlement (issue #15 — F8). */
    private String statut;          // nom technique (PAYEE/PARTIELLE/CREDIT)
    private String statutLibelle;   // libellé affichable
    private BigDecimal montantPaye;
    private BigDecimal resteDu;
    private List<PaiementDto> paiements = new ArrayList<>();

    @NotEmpty(message = "Au moins une ligne de vente est requise")
    private List<LigneVenteDto> lignesVente = new ArrayList<>();
}