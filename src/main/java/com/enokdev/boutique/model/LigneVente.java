package com.enokdev.boutique.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@Table(name = "lignes_vente")
public class LigneVente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "vente_id", nullable = false)
    private Vente vente;

    @ManyToOne
    @JoinColumn(name = "produit_id", nullable = false)
    private Produit produit;

    @Column(nullable = false)
    private Integer quantite;

    @Column(name = "prix_unitaire", nullable = false)
    private BigDecimal prixUnitaire;

    @Column(name = "montant_total", nullable = false)
    private BigDecimal montantTotal;

    /**
     * Numéros de série des unités vendues sur cette ligne (issue #17 — F2 SAV).
     * Champ optionnel : zéro, un ou (jusqu'à) un numéro par unité si la quantité
     * est supérieure à 1. Permet de retrouver la vente lors d'une réclamation.
     * Pas de suivi unité-par-unité du stock : la quantité reste gérée globalement.
     */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "ligne_vente_numeros_serie",
            joinColumns = @JoinColumn(name = "ligne_vente_id"))
    @Column(name = "numero_serie", length = 100)
    @Builder.Default
    private List<String> numerosSerie = new ArrayList<>();
}