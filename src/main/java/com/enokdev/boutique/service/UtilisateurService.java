package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.UtilisateurDto;
import com.enokdev.boutique.mapper.UtilisateurMapper;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.repository.UtilisateurRepository;
import com.enokdev.boutique.utils.PinHash;
import jakarta.persistence.EntityNotFoundException;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;


import java.sql.Date;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final UtilisateurMapper utilisateurMapper;

    public List<UtilisateurDto> getAllUtilisateurs() {
        return utilisateurRepository.findAll().stream()
                .map(utilisateurMapper::toDto)
                .collect(Collectors.toList());
    }

    public UtilisateurDto getUtilisateurById(Long id) {
        return utilisateurRepository.findById(id)
                .map(utilisateurMapper::toDto)
                .orElseThrow(() -> new EntityNotFoundException("Utilisateur non trouvé avec l'ID : " + id));
    }


    public void saveUtilisateur(UtilisateurDto utilisateurDto) {
        Utilisateur utilisateur = new Utilisateur();
        if (utilisateurDto.getRole() == null) {
            utilisateurDto.setRole(Utilisateur.Role.ADMIN);
        }
        utilisateur.setNumeroMatricule(utilisateurDto.getNumeroMatricule());
        utilisateur.setNom(utilisateurDto.getNom());
        utilisateur.setPrenom(utilisateurDto.getPrenom());
        utilisateur.setSexe(Utilisateur.Sexe.valueOf(utilisateurDto.getSexe()));
        utilisateur.setDateNaissance(Date.valueOf(utilisateurDto.getDateNaissance()).toLocalDate()); // Conversion de LocalDate en Date
        utilisateur.setIdentifiant(utilisateurDto.getIdentifiant());

        utilisateur.setRole(utilisateurDto.getRole());
        // Crypter le mot de passe avant de le sauvegarder
        String hashedPassword = BCrypt.hashpw(utilisateurDto.getMotDePasse(), BCrypt.gensalt());
        utilisateur.setMotDePasse(hashedPassword);

        utilisateurRepository.save(utilisateur);

    }

    public UtilisateurDto authenticateUtilisateur(String identifiant, String motDePasse) {
        Utilisateur utilisateur = utilisateurRepository.findByIdentifiant(identifiant)
                .orElseThrow(() -> new RuntimeException("Identifiant invalide"));

        // Vérifier le mot de passe
        if (!BCrypt.checkpw(motDePasse, utilisateur.getMotDePasse())) {
            throw new RuntimeException("Mot de passe incorrect");
        }

        return utilisateurMapper.toDto(utilisateur);
    }
    public void deleteUtilisateur(Long id) {
        utilisateurRepository.findById(id)
                .ifPresent(utilisateurRepository::delete);
    }
    public void updateProfil(UtilisateurDto utilisateurDto) {
        Utilisateur utilisateur = utilisateurRepository.findById(utilisateurDto.getId())
                .orElseThrow(() -> new EntityNotFoundException("Utilisateur non trouvé"));

        utilisateur.setNom(utilisateurDto.getNom());
        utilisateur.setPrenom(utilisateurDto.getPrenom());
        utilisateur.setSexe(Utilisateur.Sexe.valueOf(utilisateurDto.getSexe()));
        utilisateur.setIdentifiant(utilisateurDto.getIdentifiant());
        utilisateur.setRole(utilisateurDto.getRole());

        utilisateur.setDateNaissance(Date.valueOf(utilisateurDto.getDateNaissance()).toLocalDate());

        utilisateurRepository.save(utilisateur);
    }

    public void changePassword(Long userId, String oldPassword, String newPassword) {
        Utilisateur utilisateur = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Utilisateur non trouvé"));

        // Vérifier l'ancien mot de passe
        if (!BCrypt.checkpw(oldPassword, utilisateur.getMotDePasse())) {
            throw new IllegalArgumentException("Ancien mot de passe incorrect");
        }

        // Crypter le nouveau mot de passe
        String hashedPassword = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        utilisateur.setMotDePasse(hashedPassword);
        utilisateurRepository.save(utilisateur);
    }

    public List<Utilisateur.Role> getAllRoles() {
        return Arrays.asList(Utilisateur.Role.values());
    }

    /**
     * Définit (ou remplace) le code PIN de changement rapide de vendeur de
     * l'utilisateur (issue #8 — F13). Le mot de passe courant est exigé pour
     * autoriser l'opération ; le PIN est stocké HACHÉ (BCrypt), jamais en clair.
     *
     * @throws IllegalArgumentException si le mot de passe est incorrect ou le
     *                                  PIN mal formé (hors 4 à 6 chiffres).
     */
    public void definirPin(Long userId, String motDePasse, String pin) {
        if (userId == null) {
            throw new IllegalStateException("Utilisateur non connecté");
        }
        Utilisateur utilisateur = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Utilisateur non trouvé"));

        if (!BCrypt.checkpw(motDePasse, utilisateur.getMotDePasse())) {
            throw new IllegalArgumentException("Mot de passe incorrect");
        }

        if (!PinHash.estFormatValide(pin)) {
            throw new IllegalArgumentException("Le code PIN doit comporter 4 à 6 chiffres");
        }

        // Unicité : un PIN ne doit pas entrer en collision avec celui d'un autre
        // vendeur, sinon la bascule par PIN deviendrait durablement ambiguë.
        boolean collision = utilisateurRepository.findAllWithPin().stream()
                .anyMatch(autre -> !autre.getId().equals(userId)
                        && PinHash.correspond(pin, autre.getPinHash()));
        if (collision) {
            throw new IllegalArgumentException(
                    "Ce code PIN est déjà utilisé par un autre vendeur ; choisissez-en un autre");
        }

        utilisateur.setPinHash(PinHash.hacher(pin)); // re-valide le format puis hache
        utilisateurRepository.save(utilisateur);
    }

    /**
     * Supprime le code PIN de l'utilisateur (issue #8 — F13), après contrôle du
     * mot de passe courant.
     */
    public void supprimerPin(Long userId, String motDePasse) {
        if (userId == null) {
            throw new IllegalStateException("Utilisateur non connecté");
        }
        Utilisateur utilisateur = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Utilisateur non trouvé"));

        if (!BCrypt.checkpw(motDePasse, utilisateur.getMotDePasse())) {
            throw new IllegalArgumentException("Mot de passe incorrect");
        }

        utilisateur.setPinHash(null);
        utilisateurRepository.save(utilisateur);
    }

    /**
     * Authentifie un vendeur par son seul code PIN, pour la bascule rapide à la
     * caisse (issue #8 — F13). Parcourt les utilisateurs ayant un PIN et compare
     * le PIN saisi à chaque hachage.
     *
     * @throws RuntimeException si aucun utilisateur ne correspond, ou si le PIN
     *                          est ambigu (plusieurs correspondances).
     */
    public UtilisateurDto authentifierParPin(String pin) {
        if (!PinHash.estFormatValide(pin)) {
            throw new RuntimeException("Code PIN invalide");
        }

        List<Utilisateur> correspondances = utilisateurRepository.findAllWithPin().stream()
                .filter(u -> PinHash.correspond(pin, u.getPinHash()))
                .collect(Collectors.toList());

        if (correspondances.isEmpty()) {
            throw new RuntimeException("Code PIN incorrect");
        }
        if (correspondances.size() > 1) {
            // Deux vendeurs partagent le même PIN : on refuse plutôt que de
            // risquer une attribution de vente au mauvais vendeur.
            throw new RuntimeException("Code PIN ambigu : contactez l'administrateur");
        }
        return utilisateurMapper.toDto(correspondances.get(0));
    }
}
