package com.enokdev.boutique.service;

import com.enokdev.boutique.model.CompteurFacture;

import java.util.function.IntFunction;

/**
 * Logique pure (sans base de données) de la numérotation des factures
 * (issue #6 — F4). Isolée ici pour être testable unitairement de façon
 * déterministe : l'« année courante » et le magasin de compteurs sont des
 * entrées, jamais l'horloge ni la base.
 */
public final class NumeroFacture {

    /** Préfixe des numéros de facture. */
    public static final String PREFIXE = "FAC";

    private NumeroFacture() {
    }

    /**
     * Formate un numéro de facture au motif {@code FAC-AAAA-NNNNN}.
     *
     * @param annee    année civile (4 chiffres)
     * @param sequence numéro de séquence de l'année, strictement positif ;
     *                 zéro-padé sur au moins 5 chiffres (jamais tronqué au-delà)
     * @throws IllegalArgumentException si {@code sequence < 1}
     */
    public static String format(int annee, long sequence) {
        if (sequence < 1) {
            throw new IllegalArgumentException(
                    "Le numéro de séquence doit être strictement positif : " + sequence);
        }
        return String.format("%s-%04d-%05d", PREFIXE, annee, sequence);
    }

    /**
     * Attribue le prochain numéro de facture pour l'année donnée : récupère (ou
     * crée) le compteur de l'année via {@code compteurParAnnee}, l'incrémente et
     * renvoie le numéro formaté. La remise à zéro annuelle est automatique :
     * une année sans compteur démarre sa séquence à 1.
     *
     * @param annee            année de la facture
     * @param compteurParAnnee magasin get-or-create (dépôt verrouillé en prod,
     *                         {@link java.util.Map} en test)
     */
    public static String attribuer(int annee, IntFunction<CompteurFacture> compteurParAnnee) {
        CompteurFacture compteur = compteurParAnnee.apply(annee);
        return format(annee, compteur.prochainNumero());
    }
}
