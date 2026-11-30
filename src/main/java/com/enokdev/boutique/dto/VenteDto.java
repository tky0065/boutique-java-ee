package com.enokdev.boutique.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VenteDto {
    private Long id;
    /**
     * Numéro de facture FAC-AAAA-NNNNN (issue #6 — F4) ; null pour les ventes
     * anciennes. Champ en lecture seule côté affichage : attribué par le
     * serveur à la validation, jamais lu depuis le formulaire (ni dans
     * {@code save}, ni dans {@code update}).
     */
    private String numeroFacture;
    private LocalDateTime dateVente;
    private BigDecimal montantTotal;
    private String nomClient;
    /** Client enregistré rattaché (optionnel) — issue #7 F7. */
    private Long clientId;
    private Long utilisateurId;
    private List<LigneVenteDto> lignesVente;
}