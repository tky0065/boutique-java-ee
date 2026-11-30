package com.enokdev.boutique.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Analyse pure de la bascule des données de démonstration (issue #19 — F14).
 */
class DemoDataToggleTest {

    @AfterEach
    void tearDown() {
        System.clearProperty(DemoDataToggle.CLE);
    }

    @Test
    void estActive_valeursVraies() {
        assertTrue(DemoDataToggle.estActive("true"));
        assertTrue(DemoDataToggle.estActive("TRUE"));
        assertTrue(DemoDataToggle.estActive("  True  "));
        assertTrue(DemoDataToggle.estActive("1"));
        assertTrue(DemoDataToggle.estActive("oui"));
        assertTrue(DemoDataToggle.estActive("on"));
    }

    @Test
    void estActive_valeursFausses() {
        assertFalse(DemoDataToggle.estActive(null));
        assertFalse(DemoDataToggle.estActive(""));
        assertFalse(DemoDataToggle.estActive("   "));
        assertFalse(DemoDataToggle.estActive("false"));
        assertFalse(DemoDataToggle.estActive("0"));
        assertFalse(DemoDataToggle.estActive("non"));
        assertFalse(DemoDataToggle.estActive("n'importe quoi"));
    }

    @Test
    void estActiveDansEnvironnement_proprieteSystemePrioritaire() {
        System.setProperty(DemoDataToggle.CLE, "true");
        assertTrue(DemoDataToggle.estActiveDansEnvironnement());

        System.setProperty(DemoDataToggle.CLE, "false");
        assertFalse(DemoDataToggle.estActiveDansEnvironnement());
    }

    @Test
    void estActiveDansEnvironnement_defautOff() {
        // Aucune propriété système positionnée : défaut OFF (la variable
        // d'environnement BOUTIQUE_DEMO_DATA n'est pas définie dans le test).
        System.clearProperty(DemoDataToggle.CLE);
        assertFalse(DemoDataToggle.estActiveDansEnvironnement());
    }
}