package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.CreanceClientDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Logique pure des relances de créances (issue #20 — F9) : tri (montant /
 * ancienneté), filtre, calcul d'ancienneté, lien WhatsApp. Argent en
 * BigDecimal, XOF sans décimale.
 */
class RelanceCreancesTest {

    private CreanceClientDto creance(String nom, String tel, String montant,
                                     Integer ancienneteJours) {
        return CreanceClientDto.builder()
                .clientNom(nom)
                .clientTelephone(tel)
                .totalCreance(montant == null ? null : new BigDecimal(montant))
                .ancienneteJours(ancienneteJours)
                .build();
    }

    // --------------------------------------------------------- ancienneteJours

    @Test
    void anciennete_normale_estNombreDeJours() {
        LocalDate aujourdhui = LocalDate.of(2026, 1, 31);
        LocalDateTime vente = LocalDateTime.of(2026, 1, 1, 10, 0);
        assertEquals(30, RelanceCreances.ancienneteJours(vente, aujourdhui));
    }

    @Test
    void anciennete_memeJour_estZero() {
        LocalDate aujourdhui = LocalDate.of(2026, 1, 1);
        LocalDateTime vente = LocalDateTime.of(2026, 1, 1, 10, 0);
        assertEquals(0, RelanceCreances.ancienneteJours(vente, aujourdhui));
    }

    @Test
    void anciennete_dateNull_estZero() {
        assertEquals(0, RelanceCreances.ancienneteJours(null, LocalDate.of(2026, 1, 1)));
    }

    @Test
    void anciennete_dateFuture_estZero() {
        LocalDate aujourdhui = LocalDate.of(2026, 1, 1);
        LocalDateTime vente = LocalDateTime.of(2026, 1, 10, 10, 0);
        assertEquals(0, RelanceCreances.ancienneteJours(vente, aujourdhui));
    }

    // ------------------------------------------------------------------ trier

    @Test
    void tri_parMontant_decroissant_estDefaut() {
        List<CreanceClientDto> liste = List.of(
                creance("A", null, "500", 10),
                creance("B", null, "2000", 1),
                creance("C", null, "1000", 90));
        List<CreanceClientDto> trie = RelanceCreances.trier(liste, RelanceCreances.TRI_MONTANT);
        assertEquals(List.of("B", "C", "A"),
                trie.stream().map(CreanceClientDto::getClientNom).toList());
    }

    @Test
    void tri_null_critere_trieParMontant() {
        List<CreanceClientDto> liste = List.of(
                creance("A", null, "500", 10),
                creance("B", null, "2000", 1));
        List<CreanceClientDto> trie = RelanceCreances.trier(liste, null);
        assertEquals("B", trie.get(0).getClientNom());
    }

    @Test
    void tri_montant_null_traiteCommeZero() {
        List<CreanceClientDto> liste = List.of(
                creance("A", null, null, 10),
                creance("B", null, "1", 1));
        List<CreanceClientDto> trie = RelanceCreances.trier(liste, RelanceCreances.TRI_MONTANT);
        assertEquals("B", trie.get(0).getClientNom());
    }

    @Test
    void tri_parAnciennete_plusAncienDabord() {
        List<CreanceClientDto> liste = List.of(
                creance("A", null, "500", 10),
                creance("B", null, "2000", 1),
                creance("C", null, "1000", 90));
        List<CreanceClientDto> trie = RelanceCreances.trier(liste, RelanceCreances.TRI_ANCIENNETE);
        assertEquals(List.of("C", "A", "B"),
                trie.stream().map(CreanceClientDto::getClientNom).toList());
    }

    @Test
    void tri_listeNull_estVide() {
        assertTrue(RelanceCreances.trier(null, RelanceCreances.TRI_MONTANT).isEmpty());
    }

    // ----------------------------------------------------------------- filtrer

    @Test
    void filtre_parNom_insensibleCasse() {
        List<CreanceClientDto> liste = List.of(
                creance("Awa Diop", "770000001", "500", 10),
                creance("Moussa Fall", "770000002", "600", 5));
        List<CreanceClientDto> f = RelanceCreances.filtrer(liste, "awa");
        assertEquals(1, f.size());
        assertEquals("Awa Diop", f.get(0).getClientNom());
    }

    @Test
    void filtre_parTelephone() {
        List<CreanceClientDto> liste = List.of(
                creance("Awa Diop", "770000001", "500", 10),
                creance("Moussa Fall", "781234567", "600", 5));
        List<CreanceClientDto> f = RelanceCreances.filtrer(liste, "78123");
        assertEquals(1, f.size());
        assertEquals("Moussa Fall", f.get(0).getClientNom());
    }

    @Test
    void filtre_vide_renvoieTout() {
        List<CreanceClientDto> liste = List.of(
                creance("A", "1", "500", 10),
                creance("B", "2", "600", 5));
        assertEquals(2, RelanceCreances.filtrer(liste, "  ").size());
        assertEquals(2, RelanceCreances.filtrer(liste, null).size());
    }

    @Test
    void filtre_listeNull_estVide() {
        assertTrue(RelanceCreances.filtrer(null, "x").isEmpty());
    }

    @Test
    void filtre_telephone_surChiffresMalgreEspaces() {
        List<CreanceClientDto> liste = List.of(
                creance("Awa Diop", "77 000 00 01", "500", 10),
                creance("Moussa Fall", "78 123 45 67", "600", 5));
        // la saisie espacée retrouve le numéro stocké espacé (comparaison chiffres)
        List<CreanceClientDto> f = RelanceCreances.filtrer(liste, "77 000");
        assertEquals(1, f.size());
        assertEquals("Awa Diop", f.get(0).getClientNom());
    }

    // ------------------------------------------------------------- normaliserTri

    @Test
    void normaliserTri_valeursConnues_inchangees() {
        assertEquals(RelanceCreances.TRI_ANCIENNETE, RelanceCreances.normaliserTri("anciennete"));
        assertEquals(RelanceCreances.TRI_ANCIENNETE, RelanceCreances.normaliserTri("ANCIENNETE"));
        assertEquals(RelanceCreances.TRI_MONTANT, RelanceCreances.normaliserTri("montant"));
    }

    @Test
    void normaliserTri_inconnuOuNull_estMontant() {
        assertEquals(RelanceCreances.TRI_MONTANT, RelanceCreances.normaliserTri(null));
        assertEquals(RelanceCreances.TRI_MONTANT, RelanceCreances.normaliserTri("xyz"));
        assertEquals(RelanceCreances.TRI_MONTANT, RelanceCreances.normaliserTri(""));
    }

    // ------------------------------------------------------------ lienWhatsApp

    @Test
    void whatsapp_numeroNormalise_etMessageEncode() {
        String lien = RelanceCreances.lienWhatsApp("+221 77 000 00 01", "Bonjour Awa, solde dû");
        assertNotNull(lien);
        assertTrue(lien.startsWith("https://wa.me/221770000001?text="), lien);
        // espaces encodés en %20 (jamais d'espace brut ni de '+' dans l'URL)
        assertFalse(lien.contains(" "), lien);
        assertTrue(lien.contains("%20"), lien);
        assertFalse(lien.substring(lien.indexOf("?text=")).contains("+"), lien);
        assertTrue(lien.contains("Bonjour"), lien);
    }

    @Test
    void whatsapp_telephoneVide_estNull() {
        assertNull(RelanceCreances.lienWhatsApp("", "msg"));
        assertNull(RelanceCreances.lienWhatsApp(null, "msg"));
        assertNull(RelanceCreances.lienWhatsApp("   ", "msg"));
        assertNull(RelanceCreances.lienWhatsApp("abc", "msg"));
    }

    // ----------------------------------------------------------- messageRelance

    @Test
    void message_contientNomEtMontantFormate() {
        CreanceClientDto c = creance("Awa Diop", "77", "12500", 30);
        String msg = RelanceCreances.messageRelance(c);
        assertTrue(msg.contains("Awa Diop"), msg);
        // montant groupé, sans décimale (séparateur = espace insécable ou fin selon locale)
        String normalise = msg.replaceAll("[\\s\\u00A0\\u202F]+", " ");
        assertTrue(normalise.contains("12 500"), msg);
        assertTrue(msg.contains("FCFA"), msg);
    }

    @Test
    void montantFcfa_null_estZero() {
        assertEquals("0", RelanceCreances.montantFcfa(null));
    }
}
