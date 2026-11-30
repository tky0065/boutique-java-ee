package com.enokdev.boutique.repository;

import com.enokdev.boutique.model.Paiement;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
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

    /** Somme des versements encaissés pour une vente (0 si aucun). */
    public BigDecimal sumByVenteId(Long venteId) {
        TypedQuery<BigDecimal> query = em.createQuery(
                "SELECT COALESCE(SUM(p.montant), 0) FROM Paiement p WHERE p.vente.id = :venteId",
                BigDecimal.class);
        query.setParameter("venteId", venteId);
        return query.getSingleResult();
    }
}
