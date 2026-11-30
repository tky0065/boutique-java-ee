package com.enokdev.boutique.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Extraction des numéros de série saisis en texte libre (issue #17 — F2 SAV).
 */
class NumeroSerieParserTest {

    @Test
    void parser_null_estVide() {
        assertTrue(NumeroSerieParser.parser(null, 3).isEmpty());
    }

    @Test
    void parser_quantiteZero_estVide() {
        assertTrue(NumeroSerieParser.parser("SN1", 0).isEmpty());
    }

    @Test
    void parser_separeParRetoursLigne() {
        assertEquals(List.of("SN1", "SN2", "SN3"),
                NumeroSerieParser.parser("SN1\nSN2\r\nSN3", 3));
    }

    @Test
    void parser_separeParVirgulesEtPointsVirgules() {
        assertEquals(List.of("SN1", "SN2", "SN3"),
                NumeroSerieParser.parser("SN1, SN2 ; SN3", 5));
    }

    @Test
    void parser_ignoreLesEntreesVides() {
        assertEquals(List.of("SN1", "SN2"),
                NumeroSerieParser.parser("SN1,,  ,\n\nSN2\n", 5));
    }

    @Test
    void parser_supprimeLesDoublonsSansCasse() {
        // "sn1" est un doublon de "SN1" : seule la première occurrence reste.
        assertEquals(List.of("SN1", "SN2"),
                NumeroSerieParser.parser("SN1\nsn1\nSN2", 5));
    }

    @Test
    void parser_borneAuNombreDUnites() {
        // 4 numéros saisis mais quantité 2 : on garde les 2 premiers.
        assertEquals(List.of("SN1", "SN2"),
                NumeroSerieParser.parser("SN1\nSN2\nSN3\nSN4", 2));
    }

    @Test
    void parser_conserveLaCasseDOrigine() {
        assertEquals(List.of("Ab-12-Z"),
                NumeroSerieParser.parser("  Ab-12-Z  ", 1));
    }

    @Test
    void parser_tronqueLesNumerosTropLongs() {
        String tropLong = "S".repeat(150);
        List<String> resultat = NumeroSerieParser.parser(tropLong, 1);
        assertEquals(1, resultat.size());
        assertEquals(NumeroSerieParser.LONGUEUR_MAX, resultat.get(0).length(),
                "Un numéro plus long que la colonne doit être tronqué");
    }
}
