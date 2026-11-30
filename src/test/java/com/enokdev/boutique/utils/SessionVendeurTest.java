package com.enokdev.boutique.utils;

import com.enokdev.boutique.dto.UtilisateurDto;
import com.enokdev.boutique.model.Utilisateur;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests de l'établissement de la session vendeur (issue #8 — F13).
 * Vérifie qu'une bascule écrit bien l'utilisateur attendu dans la session,
 * ce qui conditionne l'attribution des ventes suivantes.
 */
class SessionVendeurTest {

    private UtilisateurDto vendeur(Long id, Utilisateur.Role role) {
        return UtilisateurDto.builder()
                .id(id)
                .nom("Dupont")
                .prenom("Awa")
                .role(role)
                .build();
    }

    @Test
    void etablir_ecritUtilisateurUserIdEtUserRole() {
        Map<String, Object> session = new HashMap<>();
        UtilisateurDto u = vendeur(42L, Utilisateur.Role.VENDEUR);

        SessionVendeur.etablir(session::put, u);

        assertSame(u, session.get(SessionVendeur.UTILISATEUR));
        assertEquals(42L, session.get(SessionVendeur.USER_ID));
        assertEquals(Utilisateur.Role.VENDEUR, session.get(SessionVendeur.USER_ROLE));
    }

    @Test
    void etablir_basculeRemplaceLeVendeurPrecedent() {
        Map<String, Object> session = new HashMap<>();
        SessionVendeur.etablir(session::put, vendeur(1L, Utilisateur.Role.ADMIN));

        // Bascule vers un autre vendeur : la session doit refléter le nouveau.
        UtilisateurDto nouveau = vendeur(2L, Utilisateur.Role.VENDEUR);
        SessionVendeur.etablir(session::put, nouveau);

        assertEquals(2L, session.get(SessionVendeur.USER_ID));
        assertEquals(Utilisateur.Role.VENDEUR, session.get(SessionVendeur.USER_ROLE));
        assertSame(nouveau, session.get(SessionVendeur.UTILISATEUR));
    }

    @Test
    void etablir_utilisateurNul_leveException() {
        Map<String, Object> session = new HashMap<>();
        assertThrows(IllegalArgumentException.class,
                () -> SessionVendeur.etablir(session::put, null));
    }
}
