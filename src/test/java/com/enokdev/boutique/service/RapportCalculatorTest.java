package com.enokdev.boutique.service;

import com.enokdev.boutique.model.LigneVente;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.service.RapportCalculator.TopVente;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests déterministes des agrégations du rapport de marge (issue #18 — F11) :
 * chiffre d'affaires, classement des meilleures ventes, détection des ruptures
 * et produits sous seuil. Montants en {@link BigDecimal}.
 */
class RapportCalculatorTest {

    private Produit produit(Long id, String nom, BigDecimal prixAchat, int stock, Integer seuil) {
        return Produit.builder()
                .id(id)
                .nom(nom)
                .description("desc")
                .prixUnitaire(new BigDecimal("1500"))
                .prixAchat(prixAchat)
                .quantiteStock(stock)
                .seuilAlerte(seuil)
                .build();
    }

    private Vente vente(BigDecimal montantTotal, LigneVente... lignes) {
        Vente v = new Vente();
        v.setMontantTotal(montantTotal);
        for (LigneVente l : lignes) {
            v.addLigneVente(l);
        }
        return v;
    }

    private LigneVente ligne(Produit p, BigDecimal prixVente, int quantite) {
        return LigneVente.builder()
                .produit(p)
                .quantite(quantite)
                .prixUnitaire(prixVente)
                .montantTotal(prixVente.multiply(BigDecimal.valueOf(quantite)))
                .build();
    }

    // ---------- Chiffre d'affaires ----------

    @Test
    void chiffreAffaires_sommeDesMontantsTotaux() {
        Produit p = produit(1L, "A", new BigDecimal("1000"), 10, 2);
        Vente v1 = vente(new BigDecimal("3000"), ligne(p, new BigDecimal("1500"), 2));
        Vente v2 = vente(new BigDecimal("1500"), ligne(p, new BigDecimal("1500"), 1));

        assertEquals(0, new BigDecimal("4500")
                .compareTo(RapportCalculator.chiffreAffaires(List.of(v1, v2))));
    }

    @Test
    void chiffreAffaires_listeVideOuNull_estZero() {
        assertEquals(0, BigDecimal.ZERO.compareTo(RapportCalculator.chiffreAffaires(List.of())));
        assertEquals(0, BigDecimal.ZERO.compareTo(RapportCalculator.chiffreAffaires(null)));
    }

    @Test
    void chiffreAffaires_montantNull_traiteCommeZero() {
        Vente v = vente(null);
        assertEquals(0, BigDecimal.ZERO.compareTo(RapportCalculator.chiffreAffaires(List.of(v))));
    }

    // ---------- Top ventes (quantités) ----------

    @Test
    void topVentes_agregeParProduitEtTrieParQuantiteDescendante() {
        Produit a = produit(1L, "Stylo", new BigDecimal("100"), 10, 2);
        Produit b = produit(2L, "Cahier", new BigDecimal("200"), 10, 2);

        Vente v1 = vente(new BigDecimal("0"), ligne(a, new BigDecimal("150"), 3), ligne(b, new BigDecimal("300"), 5));
        Vente v2 = vente(new BigDecimal("0"), ligne(a, new BigDecimal("150"), 4)); // Stylo total 7, Cahier 5

        List<TopVente> top = RapportCalculator.topVentes(List.of(v1, v2), 5);

        assertEquals(2, top.size());
        assertEquals("Stylo", top.get(0).nom());
        assertEquals(7L, top.get(0).quantite());
        assertEquals("Cahier", top.get(1).nom());
        assertEquals(5L, top.get(1).quantite());
    }

    @Test
    void topVentes_egalite_ordrePredictibleParNom() {
        Produit a = produit(1L, "Zebre", new BigDecimal("100"), 10, 2);
        Produit b = produit(2L, "Alpha", new BigDecimal("100"), 10, 2);

        Vente v = vente(new BigDecimal("0"), ligne(a, new BigDecimal("150"), 3), ligne(b, new BigDecimal("150"), 3));

        List<TopVente> top = RapportCalculator.topVentes(List.of(v), 5);
        // Même quantité -> tri secondaire par nom croissant, déterministe.
        assertEquals("Alpha", top.get(0).nom());
        assertEquals("Zebre", top.get(1).nom());
    }

    @Test
    void topVentes_respecteLaLimite() {
        Produit a = produit(1L, "A", new BigDecimal("100"), 10, 2);
        Produit b = produit(2L, "B", new BigDecimal("100"), 10, 2);
        Produit c = produit(3L, "C", new BigDecimal("100"), 10, 2);

        Vente v = vente(new BigDecimal("0"),
                ligne(a, new BigDecimal("150"), 5),
                ligne(b, new BigDecimal("150"), 4),
                ligne(c, new BigDecimal("150"), 3));

        List<TopVente> top = RapportCalculator.topVentes(List.of(v), 2);
        assertEquals(2, top.size());
        assertEquals("A", top.get(0).nom());
        assertEquals("B", top.get(1).nom());
    }

    @Test
    void topVentes_memeNomMaisProduitsDistincts_restentSepares() {
        // Deux produits homonymes mais d'id différents : la requête SQL (GROUP BY p.id)
        // les garde distincts ; le calculateur doit faire de même.
        Produit a1 = produit(1L, "Savon", new BigDecimal("100"), 10, 2);
        Produit a2 = produit(2L, "Savon", new BigDecimal("100"), 10, 2);

        Vente v = vente(new BigDecimal("0"),
                ligne(a1, new BigDecimal("150"), 3),
                ligne(a2, new BigDecimal("150"), 5));

        List<TopVente> top = RapportCalculator.topVentes(List.of(v), 5);
        assertEquals(2, top.size());
        assertEquals(5L, top.get(0).quantite());
        assertEquals(3L, top.get(1).quantite());
    }

    // ---------- Rupture / sous seuil ----------

    @Test
    void estEnRupture_vraiUniquementSiStockZero() {
        assertTrue(RapportCalculator.estEnRupture(produit(1L, "A", null, 0, 5)));
        assertFalse(RapportCalculator.estEnRupture(produit(1L, "A", null, 1, 5)));
    }

    @Test
    void estSousSeuil_vraiSiStockPositifInferieurOuEgalAuSeuil() {
        assertTrue(RapportCalculator.estSousSeuil(produit(1L, "A", null, 5, 5)));  // égal au seuil
        assertTrue(RapportCalculator.estSousSeuil(produit(1L, "A", null, 2, 5)));
        assertFalse(RapportCalculator.estSousSeuil(produit(1L, "A", null, 6, 5))); // au-dessus
        assertFalse(RapportCalculator.estSousSeuil(produit(1L, "A", null, 0, 5))); // rupture, pas "sous seuil"
    }

    @Test
    void estSousSeuil_seuilNull_faux() {
        assertFalse(RapportCalculator.estSousSeuil(produit(1L, "A", null, 3, null)));
    }

    @Test
    void filtres_separentRuptureEtSousSeuil() {
        Produit rupture = produit(1L, "Rupture", null, 0, 5);
        Produit sousSeuil = produit(2L, "Sous seuil", null, 3, 5);
        Produit ok = produit(3L, "Ok", null, 50, 5);
        List<Produit> tous = List.of(rupture, sousSeuil, ok);

        List<Produit> ruptures = RapportCalculator.enRupture(tous);
        List<Produit> sous = RapportCalculator.sousSeuil(tous);

        assertEquals(1, ruptures.size());
        assertEquals("Rupture", ruptures.get(0).getNom());
        assertEquals(1, sous.size());
        assertEquals("Sous seuil", sous.get(0).getNom());
    }
}
