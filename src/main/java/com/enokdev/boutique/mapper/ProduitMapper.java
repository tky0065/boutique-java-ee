package com.enokdev.boutique.mapper;


import com.enokdev.boutique.dto.ProduitDto;
import com.enokdev.boutique.model.Produit;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProduitMapper {

    public ProduitDto toDto(Produit produit) {
       return ProduitDto.builder()
                .id(produit.getId())
                .nom(produit.getNom())
                .description(produit.getDescription())
                .prixUnitaire(produit.getPrixUnitaire())
                .prixAchat(produit.getPrixAchat())
                .quantiteStock(produit.getQuantiteStock())
                .seuilAlerte(produit.getSeuilAlerte())
                .dureeGarantieMois(produit.getDureeGarantieMois())
                .build();
    }

    public Produit toEntity(ProduitDto dto) {
        if (dto == null) return null;

        return Produit.builder()
                .id(dto.getId())
                .nom(dto.getNom())
                .description(dto.getDescription())
                .prixUnitaire(dto.getPrixUnitaire())
                .prixAchat(dto.getPrixAchat())
                .quantiteStock(dto.getQuantiteStock())
                .seuilAlerte(dto.getSeuilAlerte())
                .dureeGarantieMois(dto.getDureeGarantieMois())
                .build();
    }



    public void updateEntityFromDto(ProduitDto dto, Produit produit) {
        if (dto == null || produit == null) return;

        produit.setNom(dto.getNom());
        produit.setDescription(dto.getDescription());
        produit.setPrixUnitaire(dto.getPrixUnitaire());
        produit.setQuantiteStock(dto.getQuantiteStock());
        produit.setSeuilAlerte(dto.getSeuilAlerte());
        // Durée de garantie modifiable via le formulaire produit (issue #17 — F2).
        produit.setDureeGarantieMois(dto.getDureeGarantieMois());
        // prixAchat volontairement non modifié ici : le coût d'achat est géré
        // uniquement via les livraisons, pas via le formulaire d'édition produit.
    }
}