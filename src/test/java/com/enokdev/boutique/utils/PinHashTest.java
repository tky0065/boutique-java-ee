package com.enokdev.boutique.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du hachage/vérification du code PIN vendeur (issue #8 — F13).
 */
class PinHashTest {

    @Test
    void hacher_puisCorrespond_memePin_estVrai() {
        String hash = PinHash.hacher("1234");
        assertTrue(PinHash.correspond("1234", hash));
    }

    @Test
    void correspond_mauvaisPin_estFaux() {
        String hash = PinHash.hacher("1234");
        assertFalse(PinHash.correspond("0000", hash));
    }

    @Test
    void hacher_neStockePasLePinEnClair() {
        String hash = PinHash.hacher("4321");
        assertNotEquals("4321", hash);
        assertFalse(hash.contains("4321"));
    }

    @Test
    void correspond_pinOuHashNul_estFaux() {
        assertFalse(PinHash.correspond(null, PinHash.hacher("1234")));
        assertFalse(PinHash.correspond("1234", null));
        assertFalse(PinHash.correspond("1234", ""));
    }

    @Test
    void correspond_hashMalForme_estFauxSansException() {
        assertFalse(PinHash.correspond("1234", "pas-un-hash-bcrypt"));
    }

    @Test
    void estFormatValide_accepte4a6Chiffres() {
        assertTrue(PinHash.estFormatValide("1234"));
        assertTrue(PinHash.estFormatValide("123456"));
    }

    @Test
    void estFormatValide_refuseTropCourtTropLongOuNonChiffres() {
        assertFalse(PinHash.estFormatValide("123"));
        assertFalse(PinHash.estFormatValide("1234567"));
        assertFalse(PinHash.estFormatValide("12a4"));
        assertFalse(PinHash.estFormatValide(null));
        assertFalse(PinHash.estFormatValide(""));
    }

    @Test
    void hacher_formatInvalide_leveException() {
        assertThrows(IllegalArgumentException.class, () -> PinHash.hacher("12"));
        assertThrows(IllegalArgumentException.class, () -> PinHash.hacher("abcd"));
    }
}
