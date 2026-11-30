package com.enokdev.boutique.service;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Logique pure de migration du texte libre {@code nomClient} (issue #7 — F7).
 */
class ClientMigrationTest {

    @Test
    void normaliserNom_trimEtCompacteLesEspaces() {
        assertEquals("Awa Diop", ClientMigration.normaliserNom("  Awa   Diop  "));
    }

    @Test
    void normaliserNom_blancOuNull_renvoieNull() {
        assertNull(ClientMigration.normaliserNom(null));
        assertNull(ClientMigration.normaliserNom("   "));
        assertNull(ClientMigration.normaliserNom(""));
    }

    @Test
    void cleNormalisee_ignoreCasseEtEspaces() {
        assertEquals(ClientMigration.cleNormalisee("Awa Diop"),
                ClientMigration.cleNormalisee("  awa   DIOP "));
    }

    @Test
    void grouperNoms_fusionneLesDoublonsEtIgnoreLesBlancs() {
        Map<String, String> distincts = ClientMigration.grouperNoms(Arrays.asList(
                "Awa Diop", "awa  diop", "  ", null, "Moussa Fall", "MOUSSA FALL"));

        // Deux clients distincts seulement (Awa Diop, Moussa Fall).
        assertEquals(2, distincts.size());
        // Le premier nom non-blanc rencontré fait foi comme forme canonique.
        assertTrue(distincts.containsValue("Awa Diop"));
        assertTrue(distincts.containsValue("Moussa Fall"));
    }

    @Test
    void grouperNoms_collectionVideOuNull_renvoieMapVide() {
        assertTrue(ClientMigration.grouperNoms(null).isEmpty());
        assertTrue(ClientMigration.grouperNoms(Arrays.asList("", "  ", null)).isEmpty());
    }
}
