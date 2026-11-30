package com.enokdev.boutique.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Créance agrégée d'un client (vue d'ensemble des créances) — issue #15 (F8),
 * étendue pour les relances F9 (issue #20). {@code totalCreance} = somme des
 * restes dus de ses ventes non soldées.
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

    /**
     * Date de la vente non soldée la plus ancienne du client — base du calcul
     * d'ancienneté pour les relances (F9). Renseignée par le {@code SELECT new}
     * JPQL via {@code MIN(v.dateVente)}.
     */
    private LocalDateTime dateVentePlusAncienne;

    /**
     * Ancienneté en jours de la créance = âge de {@link #dateVentePlusAncienne}
     * à aujourd'hui. Calculée hors base (service), donc absente du constructeur
     * JPQL.
     */
    private Integer ancienneteJours;

    /**
     * Lien WhatsApp {@code wa.me} de relance pré-rempli pour ce client (F9),
     * calculé par le service. {@code null} si le client n'a pas de téléphone
     * exploitable. Aucun envoi automatique : simple lien prêt à l'emploi.
     */
    private String lienWhatsApp;

    /**
     * Constructeur utilisé par la requête JPQL {@code SELECT new ...} de
     * {@code VenteRepository.creancesGroupeesParClient()} : les 5 champs agrégés
     * plus la date de la plus ancienne vente non soldée. {@link #ancienneteJours}
     * est calculé ensuite par le service.
     */
    public CreanceClientDto(Long clientId, String clientNom, String clientTelephone,
                            BigDecimal totalCreance, Long nombreVentes,
                            LocalDateTime dateVentePlusAncienne) {
        this.clientId = clientId;
        this.clientNom = clientNom;
        this.clientTelephone = clientTelephone;
        this.totalCreance = totalCreance;
        this.nombreVentes = nombreVentes;
        this.dateVentePlusAncienne = dateVentePlusAncienne;
    }
}
