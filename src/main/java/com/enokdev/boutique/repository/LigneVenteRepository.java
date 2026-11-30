package com.enokdev.boutique.repository;

import com.enokdev.boutique.model.LigneVente;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.model.Vente;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class LigneVenteRepository {

    @PersistenceContext
    private EntityManager em;

    public LigneVente save(LigneVente ligneVente) {
        if (ligneVente.getId() == null) {
            em.persist(ligneVente);
            return ligneVente;
        }
        return em.merge(ligneVente);
    }

    /**
     * Retrouve les lignes de vente portant un numéro de série donné (issue #17 —
     * F2 SAV). Recherche insensible à la casse et aux espaces de bord. En
     * principe un seul résultat (un numéro = une unité), mais plusieurs sont
     * possibles si le même numéro a été réutilisé : on les renvoie toutes, de la
     * vente la plus récente à la plus ancienne.
     */
    public List<LigneVente> findByNumeroSerie(String numeroSerie) {
        if (numeroSerie == null || numeroSerie.isBlank()) {
            return List.of();
        }
        return em.createQuery(
                        "SELECT lv FROM LigneVente lv JOIN lv.numerosSerie ns " +
                                "WHERE LOWER(TRIM(ns)) = LOWER(:ns) " +
                                "ORDER BY lv.vente.dateVente DESC",
                        LigneVente.class)
                .setParameter("ns", numeroSerie.trim())
                .getResultList();
    }

}