package com.enokdev.boutique.repository;

import com.enokdev.boutique.model.CompteurFacture;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

/**
 * Accès au {@link CompteurFacture} (issue #6 — F4). Suit le motif
 * {@link jakarta.persistence.EntityManager} des autres dépôts du projet.
 */
@Repository
public class CompteurFactureRepository {

    @PersistenceContext
    private EntityManager em;

    /**
     * Récupère le compteur de l'année sous <strong>verrou pessimiste en
     * écriture</strong>, en le créant (séquence à 0) s'il n'existe pas encore.
     *
     * <p>Doit être appelé dans une transaction active : le verrou sérialise les
     * attributions concurrentes pour la même année, garantissant une séquence
     * sans doublon ni trou. À la première facture d'une année, la ligne est
     * créée puis flushée afin que le verrou s'applique à une ligne persistée.</p>
     */
    public CompteurFacture trouverOuCreerVerrouille(int annee) {
        CompteurFacture compteur = em.find(CompteurFacture.class, annee, LockModeType.PESSIMISTIC_WRITE);
        if (compteur == null) {
            compteur = new CompteurFacture(annee);
            em.persist(compteur);
            // Flush pour matérialiser la ligne (et son verrou) avant l'incrément.
            em.flush();
        }
        return compteur;
    }
}
