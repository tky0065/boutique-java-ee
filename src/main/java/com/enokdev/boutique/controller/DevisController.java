package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.DevisDto;
import com.enokdev.boutique.dto.DevisResponse;
import com.enokdev.boutique.dto.VenteDto;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.service.DevisPdfService;
import com.enokdev.boutique.service.DevisService;
import com.enokdev.boutique.service.ProduitService;
import com.enokdev.boutique.utils.RequiredPermission;
import com.enokdev.boutique.utils.RequiredRole;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/**
 * Écran Devis (issue #16 — F10) : création, consultation, impression PDF et
 * transformation en facture. Accessible au vendeur et au gérant, comme les
 * ventes (le devis fait partie du parcours de vente).
 */
@Controller
@RequestMapping("/devis")
@RequiredArgsConstructor
public class DevisController {

    private final DevisService devisService;
    private final ProduitService produitService;
    private final DevisPdfService devisPdfService;
    private final Logger log = LogManager.getLogger();

    @GetMapping
    @RequiredPermission("VENTE_LIRE")
    @RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
    public String listeDevis(Model model) {
        model.addAttribute("devisList", devisService.getAllDevis());
        return "devis/liste";
    }

    @GetMapping("/nouveau")
    @RequiredPermission("VENTE_CREER")
    @RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
    public String nouveauDevisForm(Model model) {
        model.addAttribute("devis", new DevisDto());
        model.addAttribute("produits", produitService.getAllProduits());
        return "devis/form";
    }

    @PostMapping("/nouveau")
    @RequiredPermission("VENTE_CREER")
    @RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
    public String creerDevis(@ModelAttribute("devis") DevisDto devisDto,
                             HttpSession session,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                throw new IllegalStateException("Utilisateur non connecté");
            }
            devisDto.setUtilisateurId(userId);
            DevisResponse saved = devisService.save(devisDto);
            redirectAttributes.addFlashAttribute("success", "Devis créé avec succès");
            return "redirect:/devis/" + saved.getId();
        } catch (Exception e) {
            log.error("Erreur lors de la création du devis", e);
            model.addAttribute("error", "Erreur lors de la création du devis : " + e.getMessage());
            model.addAttribute("produits", produitService.getAllProduits());
            return "devis/form";
        }
    }

    @GetMapping("/{id}")
    @RequiredPermission("VENTE_LIRE")
    @RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
    public String detailDevis(@PathVariable(name = "id") Long id, Model model) {
        try {
            model.addAttribute("devis", devisService.getDevisById(id));
            return "devis/detail";
        } catch (Exception e) {
            return "redirect:/devis";
        }
    }

    @GetMapping("/{id}/pdf")
    @RequiredPermission("VENTE_LIRE")
    @RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
    public void imprimerDevis(@PathVariable(name = "id") Long id, HttpServletResponse response) {
        try {
            DevisResponse devis = devisService.getDevisById(id);
            byte[] pdf = devisPdfService.genererDevisPdf(devis);
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "inline; filename=devis-" + id + ".pdf");
            response.setContentLength(pdf.length);
            response.getOutputStream().write(pdf);
        } catch (Exception e) {
            log.error("Erreur lors de la génération du PDF du devis {}", id, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Transforme le devis en facture en un clic : délègue au vrai parcours de
     * vente (stock décrémenté, numéro FAC attribué, statut de règlement fixé),
     * puis redirige vers la facture créée.
     */
    @PostMapping("/{id}/transformer")
    @RequiredPermission("VENTE_CREER")
    @RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
    public String transformerDevis(@PathVariable(name = "id") Long id,
                                   @RequestParam(name = "montantPaye", required = false) BigDecimal montantPaye,
                                   @RequestParam(name = "moyenPaiement", required = false) String moyenPaiement,
                                   @RequestParam(name = "reference", required = false) String reference,
                                   HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        try {
            Long userId = (Long) session.getAttribute("userId");
            VenteDto vente = devisService.transformerEnFacture(id, montantPaye, moyenPaiement, reference, userId);
            redirectAttributes.addFlashAttribute("success",
                    "Devis transformé en facture " + vente.getNumeroFacture());
            return "redirect:/ventes/" + vente.getId();
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/devis/" + id;
        } catch (Exception e) {
            log.error("Erreur lors de la transformation du devis {}", id, e);
            // VenteService.save enveloppe ses erreurs métier (stock insuffisant,
            // client requis pour un crédit…) dans une RuntimeException : on
            // remonte le message de la cause pour rester lisible.
            String message = (e.getCause() != null && e.getCause().getMessage() != null)
                    ? e.getCause().getMessage() : e.getMessage();
            redirectAttributes.addFlashAttribute("error",
                    "Transformation impossible : " + message);
            return "redirect:/devis/" + id;
        }
    }

    @PostMapping("/delete/{id}")
    @RequiredPermission("VENTE_CREER")
    @RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
    public String supprimerDevis(@PathVariable(name = "id") Long id,
                                 RedirectAttributes redirectAttributes) {
        try {
            devisService.deleteDevis(id);
            redirectAttributes.addFlashAttribute("success", "Devis supprimé avec succès");
        } catch (EntityNotFoundException e) {
            redirectAttributes.addFlashAttribute("error", "Devis non trouvé");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur lors de la suppression : " + e.getMessage());
        }
        return "redirect:/devis";
    }
}
