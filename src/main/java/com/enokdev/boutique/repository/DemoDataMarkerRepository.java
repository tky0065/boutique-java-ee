package com.enokdev.boutique.repository;

import com.enokdev.boutique.model.DemoDataMarker;
import com.enokdev.boutique.model.DemoDataMarker.TypeEntite;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Accès au registre des lignes de démonstration (issue #19 — F14).
 * Suit le motif {@code EntityManager} des autres dépôts du projet.
 */
@Repository
public class DemoDataMarkerRepository {

    @PersistenceContext
    private EntityManager em;

    public DemoDataMarker save(DemoDataMarker marker) {
        if (marker.getId() == null) {
            em.persist(marker);
            return marker;
        }
        return em.merge(marker);
    }

    public long count() {
        return em.createQuery("SELECT COUNT(m) FROM DemoDataMarker m", Long.class)
                .getSingleResult();
    }

    /**
     * Identifiants des lignes semées d'un type donné, ordre d'insertion
     * (id croissant) pour un effacement déterministe.
     */
    public List<Long> findReferenceIdsByType(TypeEntite type) {
        return em.createQuery(
                        "SELECT m.referenceId FROM DemoDataMarker m " +
                                "WHERE m.typeEntite = :type ORDER BY m.id", Long.class)
                .setParameter("type", type)
                .getResultList();
    }

    /**
     * Retire du registre le marqueur d'une ligne effectivement supprimée. Un
     * marqueur non retiré (ligne de démo conservée car encore référencée par de
     * vraies données) laisse {@code count() > 0} : la situation reste visible et
     * un effacement ultérieur la retentera.
     */
    public int deleteByReference(TypeEntite type, Long referenceId) {
        return em.createQuery(
                        "DELETE FROM DemoDataMarker m " +
                                "WHERE m.typeEntite = :type AND m.referenceId = :id")
                .setParameter("type", type)
                .setParameter("id", referenceId)
                .executeUpdate();
    }
}