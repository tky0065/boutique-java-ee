package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.ProduitDto;
import com.enokdev.boutique.mapper.ProduitMapper;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.repository.ProduitRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Caisse rapide (issue #13 — F5) : recherche produit au clavier.
 *
 * <p>La caisse interroge {@link ProduitService#rechercher(String, int)} pendant
 * la frappe pour proposer des produits par nom, sans toucher la base (faux
 * dépôt reproduisant {@code findByNomContainingWithPagination}).</p>
 */
class ProduitCaisseRechercheTest {

    /** Faux dépôt en mémoire : filtre par nom, insensible à la casse, borné. */
    static class FauxProduitRepository extends ProduitRepository {
        private final List<Produit> produits;

        FauxProduitRepository(List<Produit> produits) {
            this.produits = produits;
        }

        @Override
        public List<Produit> findByNomContainingWithPagination(String nom, int startIndex, int pageSize) {
            List<Produit> res = new ArrayList<>();
            for (Produit p : produits) {
                if (p.getNom() != null && p.getNom().toLowerCase().contains(nom.toLowerCase())) {
                    res.add(p);
                }
            }
            int from = Math.min(startIndex, res.size());
            int to = Math.min(from + pageSize, res.size());
            return res.subList(from, to);
        }
    }

    private static Produit produit(long id, String nom) {
        return Produit.builder()
                .id(id).nom(nom).description("d")
                .prixUnitaire(BigDecimal.valueOf(1000))
                .quantiteStock(10).seuilAlerte(2)
                .build();
    }

    private ProduitService service(List<Produit> stock) {
        return new ProduitService(new FauxProduitRepository(stock), new ProduitMapper());
    }

    @Test
    void rechercheTrouveParNomInsensibleCasse() {
        ProduitService s = service(List.of(produit(1, "Savon Lux"), produit(2, "Sucre"), produit(3, "Lait")));
        List<ProduitDto> res = s.rechercher("sav", 10);
        assertEquals(1, res.size());
        assertEquals("Savon Lux", res.get(0).getNom());
        assertEquals(1L, res.get(0).getId());
    }

    @Test
    void rechercheRespecteLaLimite() {
        ProduitService s = service(List.of(
                produit(1, "Cafe A"), produit(2, "Cafe B"), produit(3, "Cafe C")));
        assertEquals(2, s.rechercher("cafe", 2).size());
    }

    @Test
    void rechercheVideOuBlancRenvoieListeVide() {
        ProduitService s = service(List.of(produit(1, "Savon")));
        assertTrue(s.rechercher(null, 10).isEmpty());
        assertTrue(s.rechercher("   ", 10).isEmpty());
    }
}
