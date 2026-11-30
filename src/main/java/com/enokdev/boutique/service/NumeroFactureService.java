package com.enokdev.boutique.service;

import com.enokdev.boutique.repository.CompteurFactureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

/**
 * Attribution atomique des numéros de facture (issue #6 — F4).
 *
 * <p>Le numéro est attribué <em>uniquement à la validation</em> de la vente, au
 * sein de la transaction de celle-ci ({@link Propagation#MANDATORY}) : aucun
 * numéro n'est pré-réservé, donc l'abandon d'un panier ne consomme pas de
 * numéro et ne crée pas de trou. La sérialisation entre caisses concurrentes
 * est assurée par le verrou pessimiste du dépôt.</p>
 */
@Service
@RequiredArgsConstructor
public class NumeroFactureService {

    private final CompteurFactureRepository compteurFactureRepository;

    /**
     * Attribue le prochain numéro de facture pour l'année courante, au format
     * {@code FAC-AAAA-NNNNN}. À exécuter dans la transaction de validation de la
     * vente.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public String attribuerProchainNumero() {
        return attribuerProchainNumero(Year.now().getValue());
    }

    /**
     * Variante avec année explicite (testabilité / reprise). Incrémente le
     * compteur verrouillé de l'année et renvoie le numéro formaté.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public String attribuerProchainNumero(int annee) {
        return NumeroFacture.attribuer(annee, compteurFactureRepository::trouverOuCreerVerrouille);
    }
}
