package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.CreanceClientDto;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.service.PaiementService;
import com.enokdev.boutique.utils.RequiredPermission;
import com.enokdev.boutique.utils.RequiredRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.util.List;

/**
 * Vue d'ensemble des créances : clients débiteurs et reste dû total (issue #15,
 * base de F9). Réservée aux rôles qui encaissent (ADMIN, VENDEUR).
 */
@Controller
@RequestMapping("/creances")
@RequiredArgsConstructor
@RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
@RequiredPermission("PAIEMENT_LIRE")
public class CreanceController {

    private final PaiementService paiementService;

    @GetMapping
    public String listeCreances(Model model) {
        List<CreanceClientDto> creances = paiementService.creancesParClient();
        BigDecimal total = creances.stream()
                .map(c -> c.getTotalCreance() != null ? c.getTotalCreance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("creances", creances);
        model.addAttribute("totalGeneral", total);
        return "creances/liste";
    }
}
