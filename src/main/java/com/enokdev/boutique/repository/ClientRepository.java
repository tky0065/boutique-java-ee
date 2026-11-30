package com.enokdev.boutique.repository;

import com.enokdev.boutique.model.Client;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Accès aux {@link Client} (issue #7 — F7). Suit le motif EntityManager des
 * autres dépôts du projet (cf. {@code ProduitRepository}).
 */
@Repository
public class ClientRepository {

    @PersistenceContext
    private EntityManager em;

    public Client save(Client client) {
        if (client.getId() == null) {
            em.persist(client);
            return client;
        }
        return em.merge(client);
    }

    public Optional<Client> findById(Long id) {
        return Optional.ofNullable(em.find(Client.class, id));
    }

    public List<Client> findAll() {
        return em.createQuery("SELECT c FROM Client c ORDER BY c.nom", Client.class)
                .getResultList();
    }

    public void delete(Client client) {
        em.remove(em.contains(client) ? client : em.merge(client));
    }

    public void deleteById(Long id) {
        findById(id).ifPresent(this::delete);
    }

    public Long getTotalClients() {
        return em.createQuery("SELECT COUNT(c) FROM Client c", Long.class)
                .getSingleResult();
    }

    public List<Client> findAllWithPagination(int startIndex, int pageSize) {
        return em.createQuery("SELECT c FROM Client c ORDER BY c.nom", Client.class)
                .setFirstResult(startIndex)
                .setMaxResults(pageSize)
                .getResultList();
    }

    /**
     * Recherche par nom OU téléphone (annuaire + caisse), paginée.
     */
    public List<Client> rechercherWithPagination(String terme, int startIndex, int pageSize) {
        return em.createQuery(
                        "SELECT c FROM Client c WHERE LOWER(c.nom) LIKE LOWER(:terme) " +
                                "OR c.telephone LIKE :terme ORDER BY c.nom", Client.class)
                .setParameter("terme", "%" + terme + "%")
                .setFirstResult(startIndex)
                .setMaxResults(pageSize)
                .getResultList();
    }

    public Long countRecherche(String terme) {
        return em.createQuery(
                        "SELECT COUNT(c) FROM Client c WHERE LOWER(c.nom) LIKE LOWER(:terme) " +
                                "OR c.telephone LIKE :terme", Long.class)
                .setParameter("terme", "%" + terme + "%")
                .getSingleResult();
    }

    /**
     * Recherche libre limitée (autocomplete caisse).
     */
    public List<Client> rechercher(String terme, int maxResults) {
        return em.createQuery(
                        "SELECT c FROM Client c WHERE LOWER(c.nom) LIKE LOWER(:terme) " +
                                "OR c.telephone LIKE :terme ORDER BY c.nom", Client.class)
                .setParameter("terme", "%" + terme + "%")
                .setMaxResults(maxResults)
                .getResultList();
    }

    /**
     * Premier client dont le nom correspond (casse ignorée, espaces compactés
     * côté appelant). Utilisé par la migration pour réutiliser une fiche
     * existante plutôt que d'en créer un doublon.
     */
    public Optional<Client> findFirstByNomNormalise(String nomNormalise) {
        if (nomNormalise == null) return Optional.empty();
        return em.createQuery(
                        "SELECT c FROM Client c WHERE LOWER(TRIM(c.nom)) = LOWER(:nom) ORDER BY c.id",
                        Client.class)
                .setParameter("nom", nomNormalise)
                .setMaxResults(1)
                .getResultList().stream().findFirst();
    }
}
