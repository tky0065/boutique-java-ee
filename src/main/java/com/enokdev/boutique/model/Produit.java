package com.enokdev.boutique.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Produit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String description;

    @Column(name = "prix_unitaire", nullable = false)
    private BigDecimal prixUnitaire;

    /**
     * Coût d'achat unitaire du produit, renseigné/mis à jour via les livraisons.
     * Nullable : un produit jamais livré n'a pas encore de coût d'achat connu.
     * Sert au calcul de la marge (prix de vente - coût d'achat).
     */
    @Column(name = "prix_achat")
    private BigDecimal prixAchat;

    @Column(nullable = false)
    private Integer quantiteStock;

    @Column(name = "seuil_alerte")
    private Integer seuilAlerte;

    /**
     * Durée de garantie en mois propre au produit (issue #17 — F2 SAV).
     * Nullable / {@code 0} : le produit n'a pas de garantie. Sert à calculer,
     * à partir de la date de vente, si une unité est encore sous garantie
     * (voir {@code GarantieCalculator}).
     */
    @Column(name = "duree_garantie_mois")
    private Integer dureeGarantieMois;
}
