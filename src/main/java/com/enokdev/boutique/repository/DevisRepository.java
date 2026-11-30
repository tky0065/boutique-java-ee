package com.enokdev.boutique.repository;

import com.enokdev.boutique.model.Devis;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Accès aux {@link Devis} (issue #16 — F10). Suit le motif EntityManager des
 * autres dépôts du projet (cf. {@code VenteRepository}, {@code ClientRepository}).
 */
@Repository
public class DevisRepository {

    @PersistenceContext
    private EntityManager em;

    public Devis save(Devis devis) {
        if (devis.getId() == null) {
            em.persist(devis);
            em.flush();
            return devis;
        }
        return em.merge(devis);
    }

    public Optional<Devis> findById(Long id) {
        return Optional.ofNullable(em.find(Devis.class, id));
    }

    /**
     * Charge un devis sous verrou pessimiste en écriture, à exécuter dans la
     * transaction de transformation : sérialise deux transformations
     * concurrentes du même devis (double-clic, deux onglets) pour éviter une
     * double facturation (double décrément de stock, deux numéros FAC).
     */
    public Optional<Devis> findByIdForUpdate(Long id) {
        return Optional.ofNullable(em.find(Devis.class, id, LockModeType.PESSIMISTIC_WRITE));
    }

    public List<Devis> findAll() {
        return em.createQuery(
                        "SELECT d FROM Devis d ORDER BY d.dateDevis DESC", Devis.class)
                .getResultList();
    }

    public void delete(Devis devis) {
        em.remove(em.contains(devis) ? devis : em.merge(devis));
    }

    /**
     * Nombre de devis référençant un produit. Sert à l'effacement sûr des
     * données de démo (issue #19) : un produit encore cité par un devis ne doit
     * pas être supprimé.
     */
    public long countLignesByProduitId(Long produitId) {
        return em.createQuery(
                        "SELECT COUNT(ld) FROM LigneDevis ld WHERE ld.produit.id = :id", Long.class)
                .setParameter("id", produitId)
                .getSingleResult();
    }
}
