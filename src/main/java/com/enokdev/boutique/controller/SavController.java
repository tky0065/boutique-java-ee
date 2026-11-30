package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.SavResultatDto;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.service.SavService;
import com.enokdev.boutique.utils.RequiredRole;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Service après-vente (issue #17 — F2) : recherche d'une vente par numéro de
 * série et affichage de l'état de la garantie. Accessible au vendeur et au
 * gérant (comptoir SAV).
 */
@Controller
@RequestMapping("/sav")
@RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
@RequiredArgsConstructor
public class SavController {

    private final SavService savService;
    private final Logger log = LogManager.getLogger();

    @GetMapping
    public String rechercheForm(
            @RequestParam(name = "numeroSerie", required = false) String numeroSerie,
            Model model) {
        String terme = numeroSerie != null ? numeroSerie.trim() : "";
        model.addAttribute("numeroSerie", terme);

        if (!terme.isEmpty()) {
            List<SavResultatDto> resultats = savService.rechercher(terme);
            model.addAttribute("resultats", resultats);
            model.addAttribute("rechercheEffectuee", true);
            // Terme nettoyé des retours chariot avant journalisation (anti-injection de logs).
            log.info("Recherche SAV '{}' : {} résultat(s)",
                    terme.replaceAll("[\\r\\n]", "_"), resultats.size());
        }
        return "sav/recherche";
    }
}
