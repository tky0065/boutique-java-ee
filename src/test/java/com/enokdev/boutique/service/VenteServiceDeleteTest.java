package com.enokdev.boutique.service;

import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.repository.PaiementRepository;
import com.enokdev.boutique.repository.VenteRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Garde-fou de suppression (issue #6 — F4) : une facture validée (dotée d'un
 * numéro) ne peut pas être supprimée, sinon la séquence « sans rupture »
 * sauterait. Testé avec un faux dépôt (pas de base), {@code deleteVente}
 * n'utilisant que {@link VenteRepository}.
 */
class VenteServiceDeleteTest {

    /** Faux dépôt en mémoire : une seule vente, suppression tracée. */
    static class FauxVenteRepository extends VenteRepository {
        private final Vente vente;
        boolean supprimee = false;

        FauxVenteRepository(Vente vente) {
            this.vente = vente;
        }

        @Override
        public Optional<Vente> findById(Long id) {
            return Optional.ofNullable(vente);
        }

        @Override
        public void delete(Vente v) {
            supprimee = true;
        }
    }

    /** Faux dépôt de paiements : deleteByVenteId sans base (issue #15). */
    static class FauxPaiementRepository extends PaiementRepository {
        @Override
        public int deleteByVenteId(Long venteId) {
            return 0;
        }
    }

    private VenteService venteServiceAvec(FauxVenteRepository repo) {
        // deleteVente ne touche que venteRepository et paiementRepository ; les
        // autres dépendances ne sont pas sollicitées par ce chemin.
        return new VenteService(repo, null, null, null, null,
                new FauxPaiementRepository(), null);
    }

    @Test
    void refuse_de_supprimer_une_facture_validee() {
        Vente numerotee = new Vente();
        numerotee.setId(1L);
        numerotee.setNumeroFacture("FAC-2026-00001");
        FauxVenteRepository repo = new FauxVenteRepository(numerotee);
        VenteService service = venteServiceAvec(repo);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.deleteVente(1L));
        assertTrue(ex.getMessage().contains("FAC-2026-00001"));
        assertFalse(repo.supprimee, "La vente numérotée ne doit pas être supprimée");
    }

    @Test
    void autorise_la_suppression_d_une_vente_sans_numero() {
        Vente sansNumero = new Vente();
        sansNumero.setId(2L);
        FauxVenteRepository repo = new FauxVenteRepository(sansNumero);
        VenteService service = venteServiceAvec(repo);

        assertDoesNotThrow(() -> service.deleteVente(2L));
        assertTrue(repo.supprimee, "Une vente sans numéro reste supprimable");
    }
}
