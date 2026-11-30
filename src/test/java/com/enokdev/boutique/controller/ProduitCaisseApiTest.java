package com.enokdev.boutique.controller;

import com.enokdev.boutique.mapper.ProduitMapper;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.repository.ProduitRepository;
import com.enokdev.boutique.service.ProduitService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * API caisse rapide (issue #13 — F5) : résolution d'un produit par identifiant.
 *
 * <p>Le code-barres (Code 128, issue #5) encode l'identifiant du produit ;
 * scanné, il est envoyé à {@code GET /produits/api/produit/{id}}. La réponse
 * sert à ajouter la ligne, elle ne doit PAS exposer le coût d'achat
 * ({@code prixAchat}), réservé au Gérant (cf. issue #18).</p>
 */
class ProduitCaisseApiTest {

    /** Faux dépôt : un seul produit connu par son id. */
    static class FauxProduitRepository extends ProduitRepository {
        private final Produit produit;

        FauxProduitRepository(Produit produit) {
            this.produit = produit;
        }

        @Override
        public Optional<Produit> findById(Long id) {
            return (produit != null && produit.getId().equals(id))
                    ? Optional.of(produit) : Optional.empty();
        }
    }

    private ProduitController controller(Produit stock) {
        ProduitService service = new ProduitService(new FauxProduitRepository(stock), new ProduitMapper());
        return new ProduitController(service, null, null);
    }

    private static Produit savon() {
        return Produit.builder()
                .id(42L).nom("Savon Lux").description("d")
                .prixUnitaire(BigDecimal.valueOf(500))
                .prixAchat(BigDecimal.valueOf(300)) // sensible : ne doit pas fuiter
                .quantiteStock(7).seuilAlerte(2)
                .build();
    }

    @Test
    void scanIdConnuRenvoieLeProduitSansCoutAchat() {
        ResponseEntity<String> resp = controller(savon()).produitApi(42L);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        String json = resp.getBody();
        assertNotNull(json);
        assertTrue(json.contains("Savon Lux"), "le nom doit être présent");
        assertTrue(json.contains("500"), "le prix unitaire doit être présent");
        assertTrue(json.contains("\"quantiteStock\""), "le stock doit être présent");
        assertFalse(json.contains("prixAchat"), "le coût d'achat ne doit jamais fuiter vers la caisse");
        assertFalse(json.contains("300"), "la valeur du coût d'achat ne doit pas apparaître");
    }

    @Test
    void scanIdInconnuRenvoie404() {
        ResponseEntity<String> resp = controller(savon()).produitApi(999L);
        assertEquals(HttpStatus.NOT_FOUND, resp.getStatusCode());
    }
}
