package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.UtilisateurDto;
import com.enokdev.boutique.mapper.UtilisateurMapper;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du PIN vendeur côté service (issue #8 — F13) :
 * définition (hachée, mot de passe exigé) et authentification par PIN.
 * Utilise un dépôt en mémoire pour rester un test unitaire (sans base).
 */
class UtilisateurServicePinTest {

    /** Dépôt en mémoire minimal, suffisant pour les méthodes PIN. */
    private static class FakeRepo extends UtilisateurRepository {
        final List<Utilisateur> store = new ArrayList<>();

        @Override
        public Utilisateur save(Utilisateur u) {
            if (u.getId() == null) {
                u.setId((long) (store.size() + 1));
                store.add(u);
            }
            return u;
        }

        @Override
        public Optional<Utilisateur> findById(Long id) {
            return store.stream().filter(u -> id.equals(u.getId())).findFirst();
        }

        @Override
        public List<Utilisateur> findAllWithPin() {
            return store.stream().filter(u -> u.getPinHash() != null).toList();
        }
    }

    private FakeRepo repo;
    private UtilisateurService service;

    private Utilisateur creerUtilisateur(String prenom, String motDePasseClair, Utilisateur.Role role) {
        Utilisateur u = Utilisateur.builder()
                .numeroMatricule("M" + prenom)
                .nom("Nom")
                .prenom(prenom)
                .sexe(Utilisateur.Sexe.FEMME)
                .dateNaissance(LocalDate.of(1990, 1, 1))
                .identifiant("id-" + prenom)
                .motDePasse(BCrypt.hashpw(motDePasseClair, BCrypt.gensalt()))
                .role(role)
                .build();
        return repo.save(u);
    }

    @BeforeEach
    void setUp() {
        repo = new FakeRepo();
        service = new UtilisateurService(repo, new UtilisateurMapper());
    }

    @Test
    void definirPin_stockeUnHachageNonEnClair() {
        Utilisateur u = creerUtilisateur("Awa", "motdepasse", Utilisateur.Role.VENDEUR);

        service.definirPin(u.getId(), "motdepasse", "1234");

        assertNotNull(u.getPinHash());
        assertNotEqualsPin("1234", u.getPinHash());
        assertTrue(BCrypt.checkpw("1234", u.getPinHash()));
    }

    private void assertNotEqualsPin(String clair, String hash) {
        assertFalse(hash.equals(clair));
        assertFalse(hash.contains(clair));
    }

    @Test
    void definirPin_mauvaisMotDePasse_refuse() {
        Utilisateur u = creerUtilisateur("Awa", "motdepasse", Utilisateur.Role.VENDEUR);
        assertThrows(IllegalArgumentException.class,
                () -> service.definirPin(u.getId(), "mauvais", "1234"));
        assertNull(u.getPinHash());
    }

    @Test
    void definirPin_pinMalForme_refuse() {
        Utilisateur u = creerUtilisateur("Awa", "motdepasse", Utilisateur.Role.VENDEUR);
        assertThrows(IllegalArgumentException.class,
                () -> service.definirPin(u.getId(), "motdepasse", "12"));
    }

    @Test
    void authentifierParPin_retourneLeBonVendeur() {
        creerUtilisateur("Awa", "pw1", Utilisateur.Role.VENDEUR);
        Utilisateur bob = creerUtilisateur("Bob", "pw2", Utilisateur.Role.VENDEUR);
        service.definirPin(bob.getId(), "pw2", "5678");

        UtilisateurDto dto = service.authentifierParPin("5678");

        assertEquals(bob.getId(), dto.getId());
        assertEquals("Bob", dto.getPrenom());
        assertEquals(Utilisateur.Role.VENDEUR, dto.getRole());
    }

    @Test
    void authentifierParPin_pinInconnu_leveException() {
        Utilisateur awa = creerUtilisateur("Awa", "pw1", Utilisateur.Role.VENDEUR);
        service.definirPin(awa.getId(), "pw1", "1234");

        assertThrows(RuntimeException.class, () -> service.authentifierParPin("9999"));
    }

    @Test
    void definirPin_pinDejaUtiliseParUnAutre_refuse() {
        Utilisateur awa = creerUtilisateur("Awa", "pw1", Utilisateur.Role.VENDEUR);
        Utilisateur bob = creerUtilisateur("Bob", "pw2", Utilisateur.Role.VENDEUR);
        service.definirPin(awa.getId(), "pw1", "1234");

        assertThrows(IllegalArgumentException.class,
                () -> service.definirPin(bob.getId(), "pw2", "1234"));
        assertNull(bob.getPinHash());
    }

    @Test
    void definirPin_memePinPourSoiMeme_autorise() {
        Utilisateur awa = creerUtilisateur("Awa", "pw1", Utilisateur.Role.VENDEUR);
        service.definirPin(awa.getId(), "pw1", "1234");
        // Redéfinir le même PIN pour soi-même ne doit pas être bloqué par l'unicité.
        service.definirPin(awa.getId(), "pw1", "1234");
        assertTrue(BCrypt.checkpw("1234", awa.getPinHash()));
    }

    @Test
    void authentifierParPin_pinAmbigu_leveException() {
        // État ambigu construit directement (l'unicité empêche de l'atteindre par
        // definirPin) : authentifierParPin doit refuser plutôt que choisir au hasard.
        Utilisateur awa = creerUtilisateur("Awa", "pw1", Utilisateur.Role.VENDEUR);
        Utilisateur bob = creerUtilisateur("Bob", "pw2", Utilisateur.Role.VENDEUR);
        awa.setPinHash(BCrypt.hashpw("1234", BCrypt.gensalt()));
        bob.setPinHash(BCrypt.hashpw("1234", BCrypt.gensalt()));

        assertThrows(RuntimeException.class, () -> service.authentifierParPin("1234"));
    }

    @Test
    void supprimerPin_videLeHachage() {
        Utilisateur awa = creerUtilisateur("Awa", "pw1", Utilisateur.Role.VENDEUR);
        service.definirPin(awa.getId(), "pw1", "1234");
        assertNotNull(awa.getPinHash());

        service.supprimerPin(awa.getId(), "pw1");

        assertNull(awa.getPinHash());
    }
}
