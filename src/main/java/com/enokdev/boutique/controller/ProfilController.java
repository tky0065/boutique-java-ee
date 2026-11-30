package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.UtilisateurDto;
import com.enokdev.boutique.service.UtilisateurService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfilController {

    private final UtilisateurService utilisateurService;

    @GetMapping
    public String showProfil(HttpSession session, Model model) {
        Long userId = (Long) session.getAttribute("userId");
        UtilisateurDto utilisateur = utilisateurService.getUtilisateurById(userId);
        model.addAttribute("utilisateur", utilisateur);
        return "profile/index";
    }

    @PostMapping("/update")
    public String updateProfil(
            @ModelAttribute UtilisateurDto utilisateurDto,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            utilisateurDto.setId(userId);
            utilisateurService.updateProfil(utilisateurDto);
            redirectAttributes.addFlashAttribute("success", "Profil mis à jour avec succès");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur lors de la mise à jour: " + e.getMessage());
        }
        return "redirect:/profile";
    }

    @PostMapping("/password")
    public String changePassword(
            @RequestParam(name = "oldPassword") String oldPassword,
            @RequestParam(name = "newPassword") String newPassword,
            @RequestParam(name = "confirmPassword") String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        try {
            if (!newPassword.equals(confirmPassword)) {
                throw new IllegalArgumentException("Les mots de passe ne correspondent pas");
            }
            Long userId = (Long) session.getAttribute("userId");
            utilisateurService.changePassword(userId, oldPassword, newPassword);
            redirectAttributes.addFlashAttribute("success", "Mot de passe modifié avec succès");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur: " + e.getMessage());
        }
        return "redirect:/profile";
    }

    /**
     * Définit le code PIN de changement rapide de vendeur (issue #8 — F13).
     * Exige le mot de passe courant ; le PIN est stocké haché.
     */
    @PostMapping("/pin")
    public String definirPin(
            @RequestParam(name = "motDePasse") String motDePasse,
            @RequestParam(name = "pin") String pin,
            @RequestParam(name = "confirmPin") String confirmPin,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        try {
            if (!pin.equals(confirmPin)) {
                throw new IllegalArgumentException("Les codes PIN ne correspondent pas");
            }
            Long userId = (Long) session.getAttribute("userId");
            utilisateurService.definirPin(userId, motDePasse, pin);
            redirectAttributes.addFlashAttribute("success", "Code PIN enregistré avec succès");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur: " + e.getMessage());
        }
        return "redirect:/profile";
    }

    /**
     * Supprime le code PIN de l'utilisateur (issue #8 — F13), après contrôle du
     * mot de passe courant.
     */
    @PostMapping("/pin/supprimer")
    public String supprimerPin(
            @RequestParam(name = "motDePasse") String motDePasse,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            utilisateurService.supprimerPin(userId, motDePasse);
            redirectAttributes.addFlashAttribute("success", "Code PIN supprimé");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur: " + e.getMessage());
        }
        return "redirect:/profile";
    }
}