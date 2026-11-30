package com.enokdev.boutique.repository;

import com.enokdev.boutique.model.Paiement;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Accès aux {@link Paiement} (issue #15 — F8). Suit le motif EntityManager des
 * autres dépôts du projet (cf. {@code VenteRepository}).
 */
@Repository
public class PaiementRepository {

    @PersistenceContext
    private EntityManager em;

    public Paiement save(Paiement paiement) {
        if (paiement.getId() == null) {
            em.persist(paiement);
            em.flush();
            return paiement;
        }
        return em.merge(paiement);
    }

    /** Historique des versements d'une vente, du plus ancien au plus récent. */
    public List<Paiement> findByVenteId(Long venteId) {
        TypedQuery<Paiement> query = em.createQuery(
                "SELECT p FROM Paiement p WHERE p.vente.id = :venteId ORDER BY p.datePaiement ASC, p.id ASC",
                Paiement.class);
        query.setParameter("venteId", venteId);
        return query.getResultList();
    }

    /** Supprime tous les paiements d'une vente (avant suppression de la vente, FK). */
    public int deleteByVenteId(Long venteId) {
        return em.createQuery("DELETE FROM Paiement p WHERE p.vente.id = :venteId")
                .setParameter("venteId", venteId)
                .executeUpdate();
    }

    /**
     * Versements encaissés dans une plage de dates (bornes incluses), du plus
     * ancien au plus récent. Base de la clôture de caisse journalière — rapport
     * Z (issue #21 — F12) : encaissé du jour par moyen de paiement.
     */
    public List<Paiement> findByDatePaiementBetween(LocalDateTime debut, LocalDateTime fin) {
        TypedQuery<Paiement> query = em.createQuery(
                "SELECT p FROM Paiement p WHERE p.datePaiement BETWEEN :debut AND :fin " +
                        "ORDER BY p.datePaiement ASC, p.id ASC",
                Paiement.class);
        query.setParameter("debut", debut);
        query.setParameter("fin", fin);
        return query.getResultList();
    }

    /** Somme des versements encaissés pour une vente (0 si aucun). */
    public BigDecimal sumByVenteId(Long venteId) {
        TypedQuery<BigDecimal> query = em.createQuery(
                "SELECT COALESCE(SUM(p.montant), 0) FROM Paiement p WHERE p.vente.id = :venteId",
                BigDecimal.class);
        query.setParameter("venteId", venteId);
        return query.getSingleResult();
    }
}
