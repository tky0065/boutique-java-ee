package com.enokdev.boutique.service;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Logique pure (sans base de données) de la migration du texte libre
 * {@code Vente.nomClient} vers des entités {@link com.enokdev.boutique.model.Client}
 * (issue #7 — F7).
 *
 * <p>Isolée ici pour être testable unitairement sans framework de mock : la
 * normalisation et le regroupement des noms sont des fonctions pures ;
 * l'orchestration (lecture/écriture en base) reste dans {@link ClientService}.</p>
 */
public final class ClientMigration {

    private ClientMigration() {
    }

    /**
     * Normalise un nom pour l'affichage : {@code null} -&gt; {@code null},
     * trim, et compactage des espaces internes multiples en un seul espace.
     * Renvoie {@code null} si le nom est vide/blanc.
     */
    public static String normaliserNom(String nom) {
        if (nom == null) return null;
        String compact = nom.trim().replaceAll("\\s+", " ");
        return compact.isEmpty() ? null : compact;
    }

    /**
     * Clé de rapprochement (dédoublonnage/recherche) : forme normalisée mise
     * en minuscules. {@code null} si le nom est vide/blanc.
     */
    public static String cleNormalisee(String nom) {
        String normalise = normaliserNom(nom);
        return normalise == null ? null : normalise.toLowerCase();
    }

    /**
     * Regroupe une collection de noms bruts en noms distincts à créer.
     *
     * @return map ordonnée {@code clé normalisée -> nom canonique à afficher}
     *         (le premier nom non-blanc rencontré fait foi). Les noms
     *         vides/blancs sont ignorés ; les doublons (casse/espaces) fusionnés.
     */
    public static Map<String, String> grouperNoms(Collection<String> nomsBruts) {
        Map<String, String> distincts = new LinkedHashMap<>();
        if (nomsBruts == null) return distincts;
        for (String brut : nomsBruts) {
            String cle = cleNormalisee(brut);
            if (cle == null) continue;
            distincts.putIfAbsent(cle, normaliserNom(brut));
        }
        return distincts;
    }
}
