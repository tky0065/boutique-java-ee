package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.LigneVenteDto;
import com.enokdev.boutique.dto.ProduitDto;
import com.enokdev.boutique.dto.VenteResponse;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de la génération de la facture PDF (issue #14 — F6).
 *
 * <p>On ne peut pas vérifier le rendu visuel / l'impression A5-A4 ici : ces
 * contrôles restent manuels. On vérifie en revanche de façon déterministe que
 * la sortie est un vrai PDF ({@code %PDF}), sur la bonne taille de page, et que
 * son contenu textuel reflète fidèlement la facture : numéro FAC, client,
 * articles, montants et devise.</p>
 */
class FacturePdfServiceTest {

    private final FacturePdfService service = new FacturePdfService();

    private VenteResponse venteComplete() {
        ProduitDto clavier = new ProduitDto();
        clavier.setId(1L);
        clavier.setNom("Clavier mécanique");
        ProduitDto souris = new ProduitDto();
        souris.setId(2L);
        souris.setNom("Souris sans fil");

        LigneVenteDto l1 = LigneVenteDto.builder()
                .produitId(1L).produit(clavier).quantite(2)
                .prixUnitaire(new BigDecimal("15000"))
                .montantTotal(new BigDecimal("30000"))
                .build();
        LigneVenteDto l2 = LigneVenteDto.builder()
                .produitId(2L).produit(souris).quantite(1)
                .prixUnitaire(new BigDecimal("7500"))
                .montantTotal(new BigDecimal("7500"))
                .build();

        return VenteResponse.builder()
                .id(42L)
                .numeroFacture("FAC-2026-00042")
                .dateVente(LocalDateTime.of(2026, 11, 30, 10, 30))
                .dateVenteFormatted("30/11/2026 10:30")
                .nomClient("Awa Diop")
                .clientTelephone("+221770000000")
                .utilisateurNomComplet("Moussa Sow")
                .montantTotal(new BigDecimal("37500"))
                .montantPaye(new BigDecimal("37500"))
                .resteDu(BigDecimal.ZERO)
                .statut("PAYEE")
                .statutLibelle("Payée")
                .lignesVente(List.of(l1, l2))
                .build();
    }

    private String pdfText(byte[] pdf) throws Exception {
        PdfReader reader = new PdfReader(pdf);
        try {
            StringBuilder sb = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                sb.append(PdfTextExtractor.getTextFromPage(reader, page)).append('\n');
            }
            return sb.toString();
        } finally {
            reader.close();
        }
    }

    @Test
    void produitUnPdfValide() {
        byte[] pdf = service.generateFacture(venteComplete(), FacturePdfService.FormatFacture.A5);
        assertNotNull(pdf);
        assertTrue(pdf.length > 0, "Le PDF ne doit pas être vide");
        String magic = new String(pdf, 0, 4, StandardCharsets.US_ASCII);
        assertEquals("%PDF", magic, "La sortie doit commencer par l'en-tête PDF");
    }

    @Test
    void contientLesDonneesDeLaFacture() throws Exception {
        byte[] pdf = service.generateFacture(venteComplete(), FacturePdfService.FormatFacture.A5);
        String texte = pdfText(pdf);

        assertTrue(texte.contains("FAC-2026-00042"), "Le numéro de facture doit figurer. Texte: " + texte);
        assertTrue(texte.contains("Awa Diop"), "Le nom du client doit figurer");
        assertTrue(texte.contains("Clavier mécanique"), "Le premier article doit figurer");
        assertTrue(texte.contains("Souris sans fil"), "Le second article doit figurer");
        assertTrue(texte.contains("FCFA"), "La devise doit figurer");
        // Le séparateur de milliers doit être rendu comme un espace ordinaire
        // (le service normalise l'espace fine insécable U+202F du JDK 21, absent
        // de la police Helvetica/WinAnsi, qui serait sinon supprimé → "37500").
        assertTrue(texte.contains("37 500 FCFA"),
                "Le total doit s'afficher avec un séparateur de milliers. Texte: " + texte);
    }

    @Test
    void tailleDePageA5() throws Exception {
        byte[] pdf = service.generateFacture(venteComplete(), FacturePdfService.FormatFacture.A5);
        PdfReader reader = new PdfReader(pdf);
        try {
            float largeur = reader.getPageSize(1).getWidth();
            // A5 = 419.53 x 595.28 pt ; A4 = 595.28 x 841.89 pt
            assertTrue(largeur > 418 && largeur < 421, "La largeur doit être celle de l'A5, était " + largeur);
        } finally {
            reader.close();
        }
    }

    @Test
    void tailleDePageA4() throws Exception {
        byte[] pdf = service.generateFacture(venteComplete(), FacturePdfService.FormatFacture.A4);
        PdfReader reader = new PdfReader(pdf);
        try {
            float largeur = reader.getPageSize(1).getWidth();
            assertTrue(largeur > 594 && largeur < 597, "La largeur doit être celle de l'A4, était " + largeur);
        } finally {
            reader.close();
        }
    }

    @Test
    void venteAncienneSansNumeroFacture() throws Exception {
        VenteResponse vente = venteComplete();
        vente.setNumeroFacture(null);
        byte[] pdf = service.generateFacture(vente, FacturePdfService.FormatFacture.A4);
        String texte = pdfText(pdf);
        // Pas de numéro FAC : on retombe sur l'identifiant technique #000042
        assertTrue(texte.contains("000042"), "L'identifiant technique doit servir de repli. Texte: " + texte);
    }

    @Test
    void formatNullRetombeSurA5() {
        byte[] pdf = service.generateFacture(venteComplete(), null);
        assertNotNull(pdf);
        assertTrue(pdf.length > 0);
    }

    @Test
    void parsingDuFormatTolerant() {
        assertEquals(FacturePdfService.FormatFacture.A4, FacturePdfService.FormatFacture.from("a4"));
        assertEquals(FacturePdfService.FormatFacture.A4, FacturePdfService.FormatFacture.from(" A4 "));
        assertEquals(FacturePdfService.FormatFacture.A5, FacturePdfService.FormatFacture.from("A5"));
        assertEquals(FacturePdfService.FormatFacture.A5, FacturePdfService.FormatFacture.from("xyz"));
        assertEquals(FacturePdfService.FormatFacture.A5, FacturePdfService.FormatFacture.from(null));
    }

    @Test
    void venteDePassageSansClientNiLignes() throws Exception {
        VenteResponse vente = VenteResponse.builder()
                .id(7L)
                .numeroFacture("FAC-2026-00007")
                .dateVenteFormatted("30/11/2026 12:00")
                .nomClient(null)
                .montantTotal(BigDecimal.ZERO)
                .lignesVente(List.of())
                .build();
        byte[] pdf = service.generateFacture(vente, FacturePdfService.FormatFacture.A4);
        String texte = pdfText(pdf);
        assertTrue(texte.contains("FAC-2026-00007"));
        // Repli d'affichage pour un client non renseigné.
        assertTrue(texte.contains("Client de passage"), "Texte: " + texte);
    }
}
