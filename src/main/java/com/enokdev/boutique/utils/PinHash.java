package com.enokdev.boutique.utils;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Hachage et vérification du code PIN vendeur (issue #8 — F13).
 *
 * <p>Le PIN est stocké HACHÉ, jamais en clair, en réutilisant la même
 * primitive BCrypt que le mot de passe des utilisateurs
 * ({@code UtilisateurService}). Un PIN valide comporte 4 à 6 chiffres.</p>
 */
public final class PinHash {

    private PinHash() {
    }

    /**
     * Un PIN valide : 4 à 6 chiffres (ni espace, ni lettre).
     */
    public static boolean estFormatValide(String pin) {
        return pin != null && pin.matches("\\d{4,6}");
    }

    /**
     * Hache un PIN après validation de son format.
     *
     * @throws IllegalArgumentException si le PIN n'est pas au bon format.
     */
    public static String hacher(String pin) {
        if (!estFormatValide(pin)) {
            throw new IllegalArgumentException("Le code PIN doit comporter 4 à 6 chiffres");
        }
        return BCrypt.hashpw(pin, BCrypt.gensalt());
    }

    /**
     * Vérifie un PIN candidat contre un hachage stocké. Jamais vrai si le PIN
     * ou le hachage est absent/vide, ou si le hachage n'est pas un hachage
     * BCrypt valide.
     */
    public static boolean correspond(String pin, String hash) {
        if (pin == null || hash == null || hash.isBlank()) {
            return false;
        }
        try {
            return BCrypt.checkpw(pin, hash);
        } catch (IllegalArgumentException e) {
            // Hachage mal formé : on refuse plutôt que de propager l'exception.
            return false;
        }
    }
}
