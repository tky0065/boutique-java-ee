package com.enokdev.boutique.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests du compteur de factures (issue #6 — F4).
 *
 * <p>Le compteur encapsule l'incrément atomique en mémoire ; la garantie de
 * sérialisation entre transactions concurrentes est assurée côté dépôt par un
 * verrou pessimiste (testé ici : la seule logique d'incrément monotone).</p>
 */
class CompteurFactureTest {

    @Test
    void un_nouveau_compteur_demarre_a_zero() {
        CompteurFacture compteur = new CompteurFacture(2026);
        assertEquals(2026, compteur.getAnnee());
        assertEquals(0L, compteur.getDernierNumero());
    }

    @Test
    void prochainNumero_incremente_de_maniere_monotone() {
        CompteurFacture compteur = new CompteurFacture(2026);
        assertEquals(1L, compteur.prochainNumero());
        assertEquals(2L, compteur.prochainNumero());
        assertEquals(3L, compteur.prochainNumero());
        assertEquals(3L, compteur.getDernierNumero());
    }

    @Test
    void des_compteurs_d_annees_differentes_sont_independants() {
        CompteurFacture c2025 = new CompteurFacture(2025);
        CompteurFacture c2026 = new CompteurFacture(2026);

        c2025.prochainNumero();
        c2025.prochainNumero();
        c2026.prochainNumero();

        assertEquals(2L, c2025.getDernierNumero());
        assertEquals(1L, c2026.getDernierNumero());
    }
}
