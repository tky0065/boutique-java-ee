package com.enokdev.boutique.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Créance agrégée d'un client (vue d'ensemble des créances) — issue #15 (F8),
 * base de F9. {@code totalCreance} = somme des restes dus de ses ventes non soldées.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreanceClientDto {
    private Long clientId;
    private String clientNom;
    private String clientTelephone;
    private BigDecimal totalCreance;
    private Long nombreVentes;
}
