package com.enokdev.boutique.service;

import com.enokdev.boutique.model.LigneVente;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.Vente;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests de calcul de la marge (prix de vente - coût d'achat).
 * Issue #4 — F1 Coût d'achat & marge.
 */
class MargeCalculatorTest {

    private Produit produit(BigDecimal prixAchat) {
        return Produit.builder()
                .id(1L)
                .nom("Article")
                .description("desc")
                .prixUnitaire(new BigDecimal("1500"))
                .prixAchat(prixAchat)
                .quantiteStock(10)
                .build();
    }

    private LigneVente ligne(Produit produit, BigDecimal prixVente, int quantite) {
        return LigneVente.builder()
                .produit(produit)
                .quantite(quantite)
                .prixUnitaire(prixVente)
                .montantTotal(prixVente.multiply(BigDecimal.valueOf(quantite)))
                .build();
    }

    @Test
    void margeUnitaire_estPrixVenteMoinsCoutAchat() {
        assertEquals(0, new BigDecimal("500").compareTo(
                MargeCalculator.margeUnitaire(new BigDecimal("1500"), new BigDecimal("1000"))));
    }

    @Test
    void margeUnitaire_coutNull_traiteCommeZero() {
        assertEquals(0, new BigDecimal("1500").compareTo(
                MargeCalculator.margeUnitaire(new BigDecimal("1500"), null)));
    }

    @Test
    void margeLigne_multiplieParQuantite() {
        // (1500 - 1000) * 3 = 1500
        assertEquals(0, new BigDecimal("1500").compareTo(
                MargeCalculator.margeLigne(new BigDecimal("1500"), new BigDecimal("1000"), 3)));
    }

    private Vente venteAvecLignes() {
        // new Vente() comme en production : initialise la liste lignesVente.
        Vente vente = new Vente();
        vente.setMontantTotal(BigDecimal.ZERO);
        return vente;
    }

    @Test
    void margeVente_sommeDesLignes() {
        Produit p = produit(new BigDecimal("1000"));
        Vente vente = venteAvecLignes();
        vente.addLigneVente(ligne(p, new BigDecimal("1500"), 2)); // (500)*2 = 1000
        vente.addLigneVente(ligne(p, new BigDecimal("1500"), 1)); // (500)*1 = 500

        assertEquals(0, new BigDecimal("1500").compareTo(MargeCalculator.margeVente(vente)));
    }

    @Test
    void margePeriode_sommeDesVentes() {
        Produit p = produit(new BigDecimal("1000"));

        Vente v1 = venteAvecLignes();
        v1.addLigneVente(ligne(p, new BigDecimal("1500"), 2)); // 1000

        Vente v2 = venteAvecLignes();
        v2.addLigneVente(ligne(p, new BigDecimal("1500"), 4)); // 2000

        assertEquals(0, new BigDecimal("3000").compareTo(
                MargeCalculator.margePeriode(List.of(v1, v2))));
    }

    @Test
    void margePeriode_listeVide_estZero() {
        assertEquals(0, BigDecimal.ZERO.compareTo(MargeCalculator.margePeriode(List.of())));
    }
}
