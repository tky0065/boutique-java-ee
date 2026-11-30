package com.enokdev.boutique.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Remise à la caisse (issue #13 — F5) : règle du prix de vente effectif d'une
 * ligne. Le prix soumis (modifié au clavier) est respecté et borné à
 * [0, prix catalogue] — une remise ne peut que diminuer le prix.
 */
class PrixLigneEffectifTest {

    private static final BigDecimal CATALOGUE = BigDecimal.valueOf(1000);

    @Test
    void prixNullReprendLePrixCatalogue() {
        assertEquals(CATALOGUE, VenteService.prixLigneEffectif(null, CATALOGUE));
    }

    @Test
    void remiseDiminueLePrix() {
        assertEquals(BigDecimal.valueOf(800), VenteService.prixLigneEffectif(BigDecimal.valueOf(800), CATALOGUE));
    }

    @Test
    void prixNegatifEstRameneAZero() {
        assertEquals(BigDecimal.ZERO, VenteService.prixLigneEffectif(BigDecimal.valueOf(-50), CATALOGUE));
    }

    @Test
    void prixSuperieurAuCatalogueEstPlafonne() {
        // Pas de majoration : une "remise" ne peut pas dépasser le tarif.
        assertEquals(CATALOGUE, VenteService.prixLigneEffectif(BigDecimal.valueOf(1500), CATALOGUE));
    }

    @Test
    void prixZeroEstAutorise() {
        assertEquals(BigDecimal.ZERO, VenteService.prixLigneEffectif(BigDecimal.ZERO, CATALOGUE));
    }
}
