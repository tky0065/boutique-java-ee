package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.ProduitDto;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.service.EtiquetteService;
import com.enokdev.boutique.service.EtiquetteService.LigneEtiquette;
import com.enokdev.boutique.service.ProduitService;
import com.enokdev.boutique.utils.RequiredRole;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Étiquettes code-barres / prix imprimables (issue #5 — F3).
 *
 * <p>Réservé au Gérant (ADMIN) et au Gestionnaire de stock, comme la gestion des
 * produits : les étiquettes servent la mise en rayon.</p>
 */
@Controller
@RequestMapping("/etiquettes")
@RequiredArgsConstructor
@RequiredRole({Utilisateur.Role.ADMIN, Utilisateur.Role.GESTIONNAIRE_STOCK})
public class EtiquetteController {

    private final ProduitService produitService;
    private final EtiquetteService etiquetteService;
    private final Logger log = LogManager.getLogger();

    /** Page de sélection des produits et des quantités d'étiquettes. */
    @GetMapping
    public String selection(Model model) {
        model.addAttribute("produits", produitService.getAllProduits());
        return "etiquettes/selection";
    }

    /**
     * Génère le PDF d'étiquettes pour les produits cochés.
     *
     * @param ids identifiants des produits sélectionnés (cases cochées)
     */
    @PostMapping("/pdf")
    public void genererPdf(@RequestParam(name = "ids", required = false) List<Long> ids,
                           HttpServletRequest request,
                           HttpServletResponse response) throws IOException {

        if (ids == null || ids.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/etiquettes?erreur=aucun");
            return;
        }

        List<LigneEtiquette> lignes = new ArrayList<>();
        for (Long id : ids) {
            ProduitDto produit;
            try {
                produit = produitService.getProduitById(id);
            } catch (EntityNotFoundException e) {
                log.warn("Produit introuvable ignoré pour les étiquettes : {}", id);
                continue;
            }
            int quantite = lireQuantite(request.getParameter("qte_" + id));
            lignes.add(new LigneEtiquette(produit, quantite));
        }

        if (lignes.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/etiquettes?erreur=aucun");
            return;
        }

        byte[] pdf = etiquetteService.genererEtiquettesPdf(lignes);

        String filename = "etiquettes-" +
                LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".pdf";
        // inline : ouvre le PDF dans le navigateur, prêt à imprimer (critère « imprimable »).
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "inline; filename=" + filename);
        response.setContentLength(pdf.length);
        response.getOutputStream().write(pdf);
    }

    private int lireQuantite(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return EtiquetteService.QUANTITE_MIN;
        }
        try {
            return Integer.parseInt(valeur.trim());
        } catch (NumberFormatException e) {
            return EtiquetteService.QUANTITE_MIN;
        }
    }
}
