package com.enokdev.boutique.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Logique pure de la garantie (issue #17 — F2 SAV).
 *
 * <p>Calcul déterministe : une date de vente, une durée en mois et une date de
 * référence « maintenant » fournie en entrée (pas d'horloge réelle). On vérifie
 * notamment le bord exact à {@code dateVente + N mois}.</p>
 */
class GarantieCalculatorTest {

    private static final LocalDateTime VENTE = LocalDateTime.of(2025, 1, 15, 10, 30);

    // ------------------------------------------------------------- aUneGarantie

    @Test
    void aUneGarantie_dureeNull_estFaux() {
        assertFalse(GarantieCalculator.aUneGarantie(null));
    }

    @Test
    void aUneGarantie_dureeZero_estFaux() {
        assertFalse(GarantieCalculator.aUneGarantie(0));
    }

    @Test
    void aUneGarantie_dureeNegative_estFaux() {
        assertFalse(GarantieCalculator.aUneGarantie(-3));
    }

    @Test
    void aUneGarantie_dureePositive_estVrai() {
        assertTrue(GarantieCalculator.aUneGarantie(12));
    }

    // ----------------------------------------------------------- dateExpiration

    @Test
    void dateExpiration_ajouteLesMois() {
        assertEquals(LocalDateTime.of(2026, 1, 15, 10, 30),
                GarantieCalculator.dateExpiration(VENTE, 12));
    }

    @Test
    void dateExpiration_sansGarantie_estNull() {
        assertNull(GarantieCalculator.dateExpiration(VENTE, 0));
        assertNull(GarantieCalculator.dateExpiration(VENTE, null));
    }

    @Test
    void dateExpiration_dateVenteNull_estNull() {
        assertNull(GarantieCalculator.dateExpiration(null, 12));
    }

    // ----------------------------------------------------------- estSousGarantie

    @Test
    void estSousGarantie_avantExpiration_estVrai() {
        // 11 mois après la vente, garantie 12 mois : encore valide.
        assertTrue(GarantieCalculator.estSousGarantie(VENTE, 12, VENTE.plusMonths(11)));
    }

    @Test
    void estSousGarantie_justeAvantExpiration_estVrai() {
        LocalDateTime justeAvant = VENTE.plusMonths(12).minusSeconds(1);
        assertTrue(GarantieCalculator.estSousGarantie(VENTE, 12, justeAvant));
    }

    @Test
    void estSousGarantie_borneExacte_estEchue() {
        // À exactement dateVente + 12 mois, la garantie est échue (bord strict).
        LocalDateTime borneExacte = VENTE.plusMonths(12);
        assertFalse(GarantieCalculator.estSousGarantie(VENTE, 12, borneExacte));
    }

    @Test
    void estSousGarantie_apresExpiration_estFaux() {
        assertFalse(GarantieCalculator.estSousGarantie(VENTE, 12, VENTE.plusMonths(13)));
    }

    @Test
    void estSousGarantie_sansGarantie_estFaux() {
        // Même le jour de la vente, un produit sans garantie n'est jamais couvert.
        assertFalse(GarantieCalculator.estSousGarantie(VENTE, 0, VENTE));
        assertFalse(GarantieCalculator.estSousGarantie(VENTE, null, VENTE));
    }

    @Test
    void estSousGarantie_jourDeLaVente_estVrai() {
        assertTrue(GarantieCalculator.estSousGarantie(VENTE, 12, VENTE));
    }
}
