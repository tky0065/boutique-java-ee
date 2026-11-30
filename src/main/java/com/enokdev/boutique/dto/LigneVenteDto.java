package com.enokdev.boutique.dto;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LigneVenteDto {
    private Long id;

    @NotNull(message = "Le produit est obligatoire")
    private Long produitId;
    private ProduitDto produit;
    @NotNull(message = "La quantité est obligatoire")
    @Min(value = 1, message = "La quantité doit être d'au moins 1")
    private Integer quantite;




    @NotNull(message = "Le prix unitaire est obligatoire")
    @Min(value = 0, message = "Le prix unitaire doit être positif")
    private BigDecimal prixUnitaire;

    private BigDecimal montantTotal;

    /**
     * Numéros de série saisis au formulaire (issue #17 — F2 SAV), en texte libre :
     * un par ligne ou séparés par des virgules/points-virgules. Optionnel. Le
     * service en extrait la liste nettoyée ({@link #numerosSerie}).
     */
    private String numerosSerieSaisie;

    /** Numéros de série de la ligne, nettoyés (affichage / relecture). */
    private List<String> numerosSerie;
}