package com.enokdev.boutique.repository;


import com.enokdev.boutique.model.Produit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
@Repository
public class ProduitRepository {

    @PersistenceContext
    private EntityManager em;

    public Produit save(Produit produit) {
        if (produit.getId() == null) {
            em.persist(produit);
            return produit;
        }
        return em.merge(produit);
    }

    public Optional<Produit> findById(Long id) {
        return Optional.ofNullable(em.find(Produit.class, id));
    }

    public List<Produit> findAll() {
        return em.createQuery("SELECT p FROM Produit p ORDER BY p.nom", Produit.class)
                .getResultList();
    }



    public void delete(Produit produit) {
        em.remove(em.contains(produit) ? produit : em.merge(produit));
    }

    public void deleteById(Long id) {
        findById(id).ifPresent(this::delete);
    }

    public List<Produit> findAllWithLowStock() {
        return em.createQuery(
                        "SELECT p FROM Produit p WHERE p.quantiteStock <= p.seuilAlerte ORDER BY p.quantiteStock",
                        Produit.class)
                .getResultList();
    }




    public Long getTotalProduits() {
        return  em.createQuery("SELECT COUNT(p) FROM Produit p", Long.class)
                .getSingleResult();
    }

    /**
     * Produits en rupture (stock = 0) ou sous le seuil d'alerte (stock &lt;= seuil).
     * Sert au rapport de pilotage (issue #18 — F11). Les produits en rupture avec
     * un seuil non renseigné sont inclus grâce à la condition explicite {@code = 0}.
     */
    public List<Produit> findEnRuptureOuSousSeuil() {
        return em.createQuery(
                        "SELECT p FROM Produit p WHERE p.quantiteStock = 0 "
                                + "OR (p.seuilAlerte IS NOT NULL AND p.quantiteStock <= p.seuilAlerte) "
                                + "ORDER BY p.quantiteStock ASC, p.nom ASC",
                        Produit.class)
                .getResultList();
    }

    public List<Produit> findByQuantiteStockLessThanOrEqualToSeuilAlerte() {
        return em.createQuery(
                        "SELECT p FROM Produit p WHERE p.quantiteStock <= p.seuilAlerte ORDER BY p.quantiteStock",
                        Produit.class)
                .getResultList();
    }

    public List<Produit> findAllWithPagination(int startIndex, int pageSize) {
        return em.createQuery("SELECT p FROM Produit p ORDER BY p.nom", Produit.class)
                .setFirstResult(startIndex)
                .setMaxResults(pageSize)
                .getResultList();
    }

    public List<Produit> findByNomContainingWithPagination(String nom, int startIndex, int pageSize) {
        return em.createQuery(
                        "SELECT p FROM Produit p WHERE LOWER(p.nom) LIKE LOWER(:nom) ORDER BY p.nom",
                        Produit.class)
                .setParameter("nom", "%" + nom + "%")
                .setFirstResult(startIndex)
                .setMaxResults(pageSize)
                .getResultList();
    }



    public Long countByNomContainingIgnoreCase(String nom) {
        return em.createQuery(
                        "SELECT COUNT(p) FROM Produit p WHERE LOWER(p.nom) LIKE LOWER(:nom)",
                        Long.class)
                .setParameter("nom", "%" + nom + "%")
                .getSingleResult();
    }
}
