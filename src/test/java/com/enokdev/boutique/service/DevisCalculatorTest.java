package com.enokdev.boutique.service;

import com.enokdev.boutique.model.StatutDevis;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Logique pure du devis (issue #16 — F10) : calcul du montant d'une ligne et
 * dérivation du statut effectif (en cours / transformé / expiré). Déterministe,
 * sans base — la date du jour est injectée.
 */
class DevisCalculatorTest {

    @Test
    void montant_ligne_est_prix_fois_quantite() {
        assertEquals(0, new BigDecimal("3000")
                .compareTo(DevisCalculator.montantLigne(new BigDecimal("1000"), 3)));
    }

    @Test
    void montant_ligne_null_safe() {
        assertEquals(0, BigDecimal.ZERO.compareTo(DevisCalculator.montantLigne(null, 5)));
        assertEquals(0, BigDecimal.ZERO.compareTo(DevisCalculator.montantLigne(new BigDecimal("1000"), null)));
    }

    @Test
    void en_cours_sans_expiration_reste_en_cours() {
        assertEquals(StatutDevis.EN_COURS,
                DevisCalculator.statutEffectif(StatutDevis.EN_COURS, null, LocalDate.of(2026, 1, 15)));
    }

    @Test
    void en_cours_avec_expiration_future_reste_en_cours() {
        assertEquals(StatutDevis.EN_COURS,
                DevisCalculator.statutEffectif(StatutDevis.EN_COURS,
                        LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 15)));
    }

    @Test
    void le_jour_meme_de_l_echeance_reste_valable() {
        LocalDate echeance = LocalDate.of(2026, 1, 15);
        assertEquals(StatutDevis.EN_COURS,
                DevisCalculator.statutEffectif(StatutDevis.EN_COURS, echeance, echeance));
    }

    @Test
    void echeance_depassee_rend_le_devis_expire() {
        assertEquals(StatutDevis.EXPIRE,
                DevisCalculator.statutEffectif(StatutDevis.EN_COURS,
                        LocalDate.of(2026, 1, 14), LocalDate.of(2026, 1, 15)));
    }

    @Test
    void un_devis_transforme_le_reste_meme_apres_echeance() {
        assertEquals(StatutDevis.TRANSFORME,
                DevisCalculator.statutEffectif(StatutDevis.TRANSFORME,
                        LocalDate.of(2020, 1, 1), LocalDate.of(2026, 1, 15)));
    }

    @Test
    void transformabilite() {
        // Un devis « en cours » est transformable. Un devis expiré est stocké
        // EN_COURS (EXPIRE est dérivé), donc il reste lui aussi transformable.
        assertTrue(DevisCalculator.estTransformable(StatutDevis.EN_COURS));
        // Un devis déjà transformé ne peut pas l'être une seconde fois.
        assertFalse(DevisCalculator.estTransformable(StatutDevis.TRANSFORME));
    }
}
