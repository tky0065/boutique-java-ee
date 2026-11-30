package com.enokdev.boutique.service;

import com.enokdev.boutique.model.CompteurFacture;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de la logique pure de numérotation des factures (issue #6 — F4).
 *
 * <p>Déterministes : l'« année courante » est un paramètre d'entrée, jamais
 * l'horloge système, ce qui permet de tester la remise à zéro annuelle sans
 * attendre un vrai changement d'année. Le « magasin » de compteurs est une
 * simple {@link Map} en mémoire (le service réel le remplace par un dépôt
 * verrouillé en base).</p>
 */
class NumeroFactureTest {

    @Test
    void format_applique_le_motif_FAC_AAAA_NNNNN() {
        assertEquals("FAC-2026-00001", NumeroFacture.format(2026, 1));
        assertEquals("FAC-2026-00042", NumeroFacture.format(2026, 42));
        assertEquals("FAC-2025-12345", NumeroFacture.format(2025, 12345));
    }

    @Test
    void format_ne_tronque_pas_au_dela_de_cinq_chiffres() {
        // Le zéro-padding est un minimum, pas un plafond : une boutique qui
        // dépasse 99 999 factures dans l'année garde un numéro complet et unique.
        assertEquals("FAC-2026-100000", NumeroFacture.format(2026, 100_000));
    }

    @Test
    void format_rejette_une_sequence_non_strictement_positive() {
        assertThrows(IllegalArgumentException.class, () -> NumeroFacture.format(2026, 0));
        assertThrows(IllegalArgumentException.class, () -> NumeroFacture.format(2026, -1));
    }

    @Test
    void attribution_est_sequentielle_et_sans_trou_dans_une_annee() {
        IntFunction<CompteurFacture> store = memoire();

        assertEquals("FAC-2025-00001", NumeroFacture.attribuer(2025, store));
        assertEquals("FAC-2025-00002", NumeroFacture.attribuer(2025, store));
        assertEquals("FAC-2025-00003", NumeroFacture.attribuer(2025, store));
    }

    @Test
    void deux_attributions_ne_partagent_jamais_un_numero() {
        IntFunction<CompteurFacture> store = memoire();

        String a = NumeroFacture.attribuer(2025, store);
        String b = NumeroFacture.attribuer(2025, store);
        assertNotEquals(a, b);
    }

    @Test
    void le_compteur_repart_a_00001_au_changement_d_annee() {
        IntFunction<CompteurFacture> store = memoire();

        NumeroFacture.attribuer(2025, store); // 00001
        NumeroFacture.attribuer(2025, store); // 00002

        // Changement d'année : nouvelle séquence, remise à zéro.
        assertEquals("FAC-2026-00001", NumeroFacture.attribuer(2026, store));

        // Les séquences des deux années sont indépendantes : revenir sur 2025
        // continue là où elle s'était arrêtée (00003), sans collision avec 2026.
        assertEquals("FAC-2025-00003", NumeroFacture.attribuer(2025, store));
        assertEquals("FAC-2026-00002", NumeroFacture.attribuer(2026, store));
    }

    /** Magasin de compteurs en mémoire, créant la ligne à la volée (get-or-create). */
    private static IntFunction<CompteurFacture> memoire() {
        Map<Integer, CompteurFacture> compteurs = new HashMap<>();
        return annee -> compteurs.computeIfAbsent(annee, CompteurFacture::new);
    }
}
