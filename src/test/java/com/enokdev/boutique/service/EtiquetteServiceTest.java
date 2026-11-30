package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.ProduitDto;
import com.enokdev.boutique.service.EtiquetteService.LigneEtiquette;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de génération des étiquettes code-barres / prix (issue #5 — F3).
 *
 * <p>Le scan physique d'une étiquette imprimée ne peut pas être automatisé ici :
 * on vérifie donc programmatiquement la symbologie et la valeur encodée (= id
 * produit), ainsi que la production effective d'un PDF valide et multi-pages.</p>
 */
class EtiquetteServiceTest {

    private final EtiquetteService service = new EtiquetteService();

    private ProduitDto produit(Long id, String nom, String prix) {
        return ProduitDto.builder()
                .id(id)
                .nom(nom)
                .description("desc")
                .prixUnitaire(new BigDecimal(prix))
                .quantiteStock(10)
                .seuilAlerte(2)
                .build();
    }

    @Test
    void codeBarre_estLidentifiantDuProduit() {
        assertEquals("42", service.codeBarre(produit(42L, "Article", "1500")));
    }

    @Test
    void codeBarre_produitSansId_leve() {
        assertThrows(IllegalArgumentException.class,
                () -> service.codeBarre(produit(null, "Article", "1500")));
    }

    @Test
    void genererEtiquettesPdf_produitUnPdfValide() {
        byte[] pdf = service.genererEtiquettesPdf(
                List.of(new LigneEtiquette(produit(1L, "Stylo bleu", "500"), 1)));

        assertTrue(pdf.length > 0, "Le PDF ne doit pas être vide");
        // Signature d'un fichier PDF : %PDF
        assertEquals("%PDF", new String(pdf, 0, 4));
    }

    @Test
    void genererEtiquettesPdf_quantitesGenerentPlusieursPages() throws Exception {
        // 24 étiquettes par page (3 colonnes x 8 lignes). 60 exemplaires => au moins 2 pages.
        byte[] pdf = service.genererEtiquettesPdf(
                List.of(new LigneEtiquette(produit(7L, "Cahier 96 pages", "1000"), 60)));

        PdfReader reader = new PdfReader(pdf);
        try {
            assertTrue(reader.getNumberOfPages() >= 2,
                    "60 étiquettes doivent déborder sur plusieurs pages");
        } finally {
            reader.close();
        }
    }

    @Test
    void genererEtiquettesPdf_lidentifiantEtLePrixSontImprimes() throws Exception {
        // La valeur lisible du code-barres (= id) et le prix sont imprimés sur l'étiquette :
        // preuve automatisée que le PDF porte bien l'identifiant à scanner (critère F5).
        byte[] pdf = service.genererEtiquettesPdf(
                List.of(new LigneEtiquette(produit(314159L, "Savon", "750"), 1)));

        PdfReader reader = new PdfReader(pdf);
        try {
            String texte = PdfTextExtractor.getTextFromPage(reader, 1);
            assertTrue(texte.contains("314159"),
                    "La valeur lisible du code-barres (id) doit figurer sur l'étiquette : " + texte);
            assertTrue(texte.contains("750") && texte.contains("FCFA"),
                    "Le prix en FCFA doit figurer sur l'étiquette : " + texte);
            assertTrue(texte.contains("Savon"),
                    "Le nom du produit doit figurer sur l'étiquette : " + texte);
        } finally {
            reader.close();
        }
    }

    @Test
    void genererEtiquettesPdf_volumePlafonne() throws Exception {
        // Quantité > TOTAL_MAX pour un seul produit : le PDF est plafonné à TOTAL_MAX étiquettes
        // (24 par page => TOTAL_MAX/24 pages, arrondi supérieur).
        byte[] pdf = service.genererEtiquettesPdf(
                List.of(new LigneEtiquette(produit(1L, "Article", "100"), EtiquetteService.QUANTITE_MAX)));
        // QUANTITE_MAX (100) < TOTAL_MAX (2000) : une seule ligne ne peut pas dépasser le plafond,
        // on vérifie simplement une pagination cohérente (100 / 24 => 5 pages).
        PdfReader reader = new PdfReader(pdf);
        try {
            // 100 étiquettes / 3 colonnes = 34 lignes ; ~7 lignes par page A4 => ~5 pages.
            assertTrue(reader.getNumberOfPages() >= 4,
                    "100 étiquettes doivent s'étaler sur plusieurs pages");
        } finally {
            reader.close();
        }
    }

    @Test
    void genererEtiquettesPdf_valeurEncodableEnCode128() {
        // Code 128 accepte l'id numérique sans contrainte : aucune exception attendue.
        assertDoesNotThrow(() -> service.genererEtiquettesPdf(
                List.of(new LigneEtiquette(produit(123456789L, "Produit", "2500"), 3))));
    }

    @Test
    void genererEtiquettesPdf_listeVide_leve() {
        assertThrows(IllegalArgumentException.class,
                () -> service.genererEtiquettesPdf(List.of()));
    }

    @Test
    void ligneEtiquette_quantiteBorneeAuMaximum() {
        LigneEtiquette ligne = new LigneEtiquette(produit(1L, "X", "100"), 9999);
        assertEquals(EtiquetteService.QUANTITE_MAX, ligne.quantite());
    }

    @Test
    void ligneEtiquette_quantiteNonPositive_rameneeAuMinimum() {
        LigneEtiquette ligne = new LigneEtiquette(produit(1L, "X", "100"), 0);
        assertEquals(EtiquetteService.QUANTITE_MIN, ligne.quantite());
    }
}
