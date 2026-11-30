package com.enokdev.boutique.config;

/**
 * Lecture et interprétation de la bascule des données de démonstration
 * (issue #19 — F14), via la variable d'environnement (ou propriété système)
 * {@code BOUTIQUE_DEMO_DATA}.
 *
 * <p>Logique pure et sans état, isolée ici pour être testable unitairement :</p>
 * <ul>
 *   <li>{@code true} / {@code 1} / {@code oui} / {@code on} (casse et espaces
 *       ignorés) → démo <strong>activée</strong> (chargement au démarrage) ;</li>
 *   <li>toute autre valeur, ou l'absence de valeur (défaut) → démo
 *       <strong>désactivée</strong> (effacement au démarrage si présente).</li>
 * </ul>
 */
public final class DemoDataToggle {

    /** Nom de la variable d'environnement / propriété système de la bascule. */
    public static final String CLE = "BOUTIQUE_DEMO_DATA";

    private DemoDataToggle() {
    }

    /**
     * Interprète une valeur brute en booléen d'activation. {@code null}/blanc
     * ou valeur non reconnue → {@code false} (défaut OFF).
     */
    public static boolean estActive(String valeurBrute) {
        if (valeurBrute == null) {
            return false;
        }
        String v = valeurBrute.trim().toLowerCase();
        return v.equals("true") || v.equals("1") || v.equals("oui") || v.equals("on");
    }

    /**
     * Résout la valeur effective de la bascule : propriété système prioritaire
     * (utile aux tests), puis variable d'environnement.
     */
    public static boolean estActiveDansEnvironnement() {
        String systeme = System.getProperty(CLE);
        if (systeme != null) {
            return estActive(systeme);
        }
        return estActive(System.getenv(CLE));
    }
}