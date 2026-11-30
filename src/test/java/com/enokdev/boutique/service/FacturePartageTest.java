package com.enokdev.boutique.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du lien de partage WhatsApp (issue #14 — F6). On vérifie l'encodage du
 * texte, la normalisation du téléphone et l'absence d'URL protégée dans le
 * message.
 */
class FacturePartageTest {

    @Test
    void normalisationDuTelephone() {
        // International explicite : conservé en chiffres (sans le +).
        assertEquals("221770000000", FacturePartage.numeroInternational("+221 77 000 00 00"));
        // Préfixe 00 d'appel international : remplacé implicitement.
        assertEquals("221770000000", FacturePartage.numeroInternational("00221770000000"));
        // Numéro local ambigu (pas d'indicatif pays) : non pré-rempli.
        assertEquals("", FacturePartage.numeroInternational("77 000 00 00"));
        assertEquals("", FacturePartage.numeroInternational("0770000000"));
        assertEquals("", FacturePartage.numeroInternational(null));
        assertEquals("", FacturePartage.numeroInternational("   "));
    }

    @Test
    void lienContientLesDonneesEtEstEncode() {
        String lien = FacturePartage.lienWhatsapp("BOUTIQUE", "FAC-2026-00042",
                "37 500 FCFA", "Payée", "+221770000000");

        assertTrue(lien.startsWith("https://wa.me/221770000000?text="),
                "Le destinataire international doit être pré-rempli : " + lien);
        assertTrue(lien.contains("FAC-2026-00042"), "Le numéro doit figurer : " + lien);
        // Le texte est encodé : l'espace devient +, FCFA reste lisible.
        assertTrue(lien.contains("37+500+FCFA"), "Le total encodé doit figurer : " + lien);
        assertTrue(lien.contains("Pay%C3%A9e"), "Le statut encodé doit figurer : " + lien);
        // Rien ne doit renvoyer vers l'endpoint PDF protégé par la session.
        assertFalse(lien.contains("/factures/"), "Le message ne doit pas contenir de lien protégé : " + lien);
    }

    @Test
    void sansTelephoneOuvreWhatsappSansDestinataire() {
        String lien = FacturePartage.lienWhatsapp("BOUTIQUE", "FAC-2026-00001",
                "1 000 FCFA", null, null);
        assertTrue(lien.startsWith("https://wa.me/?text="), "Lien: " + lien);
    }
}
