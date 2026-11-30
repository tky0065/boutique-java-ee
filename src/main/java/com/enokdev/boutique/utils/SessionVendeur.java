package com.enokdev.boutique.utils;

import com.enokdev.boutique.dto.UtilisateurDto;

import java.util.function.BiConsumer;

/**
 * Établit dans la session HTTP le vendeur actif (issue #8 — F13).
 *
 * <p>Centralise les trois attributs de session déjà utilisés par
 * l'application ({@code utilisateur}, {@code userId}, {@code userRole}) de
 * sorte que la connexion initiale ({@code AuthController}) et la bascule
 * rapide de vendeur par PIN ({@code VenteController}) écrivent exactement la
 * même chose. Les nouvelles ventes étant attribuées à partir de
 * {@code session.getAttribute("userId")}, réétablir ces attributs suffit à
 * réattribuer la caisse au bon vendeur.</p>
 *
 * <p>Le point d'écriture est passé sous forme de {@link BiConsumer} (par
 * exemple {@code session::setAttribute}) afin de rester testable sans
 * conteneur de servlets.</p>
 */
public final class SessionVendeur {

    public static final String UTILISATEUR = "utilisateur";
    public static final String USER_ID = "userId";
    public static final String USER_ROLE = "userRole";

    private SessionVendeur() {
    }

    /**
     * Écrit le vendeur donné dans la session via {@code setAttribute}.
     *
     * @throws IllegalArgumentException si l'utilisateur est nul.
     */
    public static void etablir(BiConsumer<String, Object> setAttribute, UtilisateurDto utilisateur) {
        if (utilisateur == null) {
            throw new IllegalArgumentException("Utilisateur requis pour établir la session");
        }
        setAttribute.accept(UTILISATEUR, utilisateur);
        setAttribute.accept(USER_ID, utilisateur.getId());
        setAttribute.accept(USER_ROLE, utilisateur.getRole());
    }
}
