package com.enokdev.boutique.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Extraction des numéros de série saisis en texte libre (issue #17 — F2 SAV).
 *
 * <p>Logique pure (sans base), testable unitairement. Les numéros peuvent être
 * saisis un par ligne ou séparés par des virgules / points-virgules. On nettoie
 * (trim), on retire les entrées vides, on supprime les doublons sans tenir
 * compte de la casse (première occurrence conservée), et on borne le nombre de
 * numéros à la quantité vendue (au plus un numéro par unité).</p>
 */
public final class NumeroSerieParser {

    /**
     * Longueur maximale d'un numéro de série, alignée sur la colonne
     * {@code numero_serie} (length = 100). Un numéro plus long est tronqué pour
     * éviter un échec d'insertion en base.
     */
    public static final int LONGUEUR_MAX = 100;

    private NumeroSerieParser() {
    }

    /**
     * @param saisie   texte libre saisi au formulaire (peut être {@code null}).
     * @param quantite quantité vendue sur la ligne ; borne le nombre de numéros
     *                 conservés (un par unité). Une valeur {@code <= 0} donne une
     *                 liste vide.
     * @return la liste nettoyée et bornée des numéros de série (jamais {@code null}).
     */
    public static List<String> parser(String saisie, int quantite) {
        List<String> resultat = new ArrayList<>();
        if (saisie == null || quantite <= 0) {
            return resultat;
        }
        // Clé en minuscule -> valeur d'origine, pour dédupliquer sans casse en
        // conservant la première occurrence telle que saisie.
        Map<String, String> vus = new LinkedHashMap<>();
        for (String brut : saisie.split("[\\r\\n,;]+")) {
            String numero = brut.trim();
            if (numero.isEmpty()) {
                continue;
            }
            if (numero.length() > LONGUEUR_MAX) {
                numero = numero.substring(0, LONGUEUR_MAX);
            }
            vus.putIfAbsent(numero.toLowerCase(), numero);
        }
        for (String numero : vus.values()) {
            if (resultat.size() >= quantite) {
                break;
            }
            resultat.add(numero);
        }
        return resultat;
    }
}
