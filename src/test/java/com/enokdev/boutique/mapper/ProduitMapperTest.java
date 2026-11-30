package com.enokdev.boutique.mapper;

import com.enokdev.boutique.dto.ProduitDto;
import com.enokdev.boutique.model.Produit;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Garantit que le coût d'achat (prixAchat) n'est pas perdu lors des conversions
 * DTO/entité — le motif saveProduit réécrit l'entité complète par id (issue #4).
 */
class ProduitMapperTest {

    private final ProduitMapper mapper = new ProduitMapper();

    private Produit produitAvecCout(BigDecimal prixAchat) {
        return Produit.builder()
                .id(7L)
                .nom("Article")
                .description("desc")
                .prixUnitaire(new BigDecimal("1500"))
                .prixAchat(prixAchat)
                .quantiteStock(5)
                .seuilAlerte(2)
                .build();
    }

    @Test
    void prixAchat_survitAuRoundTrip_entity_dto_entity() {
        Produit source = produitAvecCout(new BigDecimal("1000"));
        ProduitDto dto = mapper.toDto(source);
        assertEquals(0, new BigDecimal("1000").compareTo(dto.getPrixAchat()));

        Produit back = mapper.toEntity(dto);
        assertEquals(0, new BigDecimal("1000").compareTo(back.getPrixAchat()));
    }

    @Test
    void updateEntityFromDto_preserveLePrixAchatExistant() {
        // Le formulaire produit ne transmet pas prixAchat : il ne doit pas l'effacer.
        Produit existant = produitAvecCout(new BigDecimal("1000"));
        ProduitDto formulaire = ProduitDto.builder()
                .id(7L)
                .nom("Article modifié")
                .description("desc")
                .prixUnitaire(new BigDecimal("1800"))
                .prixAchat(null) // non saisi sur le formulaire
                .quantiteStock(5)
                .seuilAlerte(2)
                .build();

        mapper.updateEntityFromDto(formulaire, existant);

        assertEquals(0, new BigDecimal("1000").compareTo(existant.getPrixAchat()));
        assertEquals("Article modifié", existant.getNom());
    }

    @Test
    void prixAchat_null_resteNull() {
        Produit source = produitAvecCout(null);
        assertNull(mapper.toDto(source).getPrixAchat());
    }
}
