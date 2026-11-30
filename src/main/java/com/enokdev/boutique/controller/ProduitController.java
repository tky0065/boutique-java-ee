package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.LivraisonDetailDto;
import com.enokdev.boutique.dto.PageResponse;
import com.enokdev.boutique.dto.ProduitDto;
import com.enokdev.boutique.dto.VenteDetailDto;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.service.LivraisonService;
import com.enokdev.boutique.service.ProduitService;
import com.enokdev.boutique.service.VenteService;
import com.enokdev.boutique.utils.RequiredPermission;
import com.enokdev.boutique.utils.RequiredRole;
import com.google.gson.Gson;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;


@Controller
@RequestMapping("/produits")
@RequiredArgsConstructor
public class ProduitController {

    private final ProduitService produitService;
    private final VenteService venteService;
    private final LivraisonService livraisonService;

    @GetMapping("/liste")
    public String listeProduits(
            Model model,
            @RequestParam(required = false, name = "search") String search,
            @RequestParam(defaultValue = "0",name = "page") int page,
            @RequestParam(defaultValue = "5",name = "size") int size) {

        PageResponse<ProduitDto> produits;

        if (search != null && !search.isEmpty()) {
            produits = produitService.rechercherParNomPagine(search, page, size);
        } else {
            produits = produitService.getAllProduitsPagines(page, size);
        }

        model.addAttribute("produits", produits);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("search", search);

        return "produits/liste";
    }

    @RequiredPermission("PRODUIT_CREER")
    @RequiredRole({Utilisateur.Role.ADMIN, Utilisateur.Role.GESTIONNAIRE_STOCK})
    @GetMapping("/nouveau")
    public String nouveauProduitForm(Model model) {
        model.addAttribute("produit", new ProduitDto());
        return "produits/form";
    }

    @RequiredRole({Utilisateur.Role.ADMIN, Utilisateur.Role.GESTIONNAIRE_STOCK})
    @PostMapping("/nouveau")
    public String ajouterProduit(@Valid @ModelAttribute("produit") ProduitDto produitDto,
                                 BindingResult result,
                                 RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "produits/form";
        }

        try {
            // Le coût d'achat est renseigné uniquement via les livraisons, jamais au
            // moment de la création : on ignore toute valeur transmise par le formulaire.
            produitDto.setPrixAchat(null);
            produitService.saveProduit(produitDto);
            redirectAttributes.addFlashAttribute("success", "Produit ajouté avec succès");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur lors de l'ajout du produit");
        }
        return "redirect:/produits/liste";
    }

    @GetMapping("/{id}")
    public String detailProduit(@PathVariable(name = "id") Long id, Model model) {
        try {
            ProduitDto produit = produitService.getProduitById(id);
            model.addAttribute("produit", produit);

            // Récupérer les ventes récentes pour ce produit
            LocalDateTime debut = LocalDateTime.now().minusDays(30); // 30 derniers jours
            LocalDateTime fin = LocalDateTime.now();

            List<VenteDetailDto> ventesRecentes = venteService.getVentesParProduit(id, debut, fin);

            List<LivraisonDetailDto> livraisonsRecentes = livraisonService.getLivraisonsParProduit(id, debut, fin);

            model.addAttribute("ventesRecentes", ventesRecentes);
            model.addAttribute("livraisonsRecentes", livraisonsRecentes);

            return "produits/detail";

        } catch (Exception e) {
            return "redirect:/produits/liste";
        }
    }



    @RequiredRole({Utilisateur.Role.ADMIN, Utilisateur.Role.GESTIONNAIRE_STOCK})
    @GetMapping("/editer/{id}")
    public String editerProduitForm(@PathVariable(name = "id") Long id, Model model) {
        try {
            model.addAttribute("produit", produitService.getProduitById(id));
            return "produits/edite";
        } catch (Exception e) {
            return "redirect:/produits/liste";
        }
    }

    @RequiredRole({Utilisateur.Role.ADMIN, Utilisateur.Role.GESTIONNAIRE_STOCK})
    @PostMapping("/editer/{id}")
    public String editerProduit(@PathVariable(name = "id") Long id,
                                @Valid @ModelAttribute("produit") ProduitDto produitDto,
                                BindingResult result,
                                RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "produits/edite";
        }

        try {
            produitService.updateProduit(id, produitDto);
            redirectAttributes.addFlashAttribute("success", "Produit mis à jour avec succès");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur lors de la mise à jour du produit");
        }
        return "redirect:/produits/liste";
    }

    @RequiredPermission("PRODUIT_SUPPRIMER")
    @RequiredRole({Utilisateur.Role.ADMIN, Utilisateur.Role.GESTIONNAIRE_STOCK})
    @PostMapping("/delete/{id}")
    public String supprimerProduit(@PathVariable(name = "id") Long id,
                                    RedirectAttributes redirectAttributes) {
        try {
            var  produict = produitService.getProduitById(id);
            if (produict != null) {
                produitService.deleteProduit(id);
            }
            redirectAttributes.addFlashAttribute("success",
                    "Produit supprimé avec succès");
        } catch (EntityNotFoundException e) {
            redirectAttributes.addFlashAttribute("error",
                    "Produit non trouvé");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Erreur lors de la suppression: " + e.getMessage());
        }
        return "redirect:/produits/liste";
    }

    @GetMapping("/api/stock/{id}")
    @ResponseBody
    public ResponseEntity<Integer> getStock(@PathVariable(name = "id") Long id) {
        try {
            ProduitDto produit = produitService.getProduitById(id);
            return ResponseEntity.ok(produit.getQuantiteStock());
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    // --- API Caisse rapide (issue #13 — F5) -------------------------------
    // Sérialisation Gson explicite (comme l'annuaire clients), pour ne pas
    // dépendre d'un convertisseur de message JSON et pour maîtriser les champs
    // exposés : la caisse ne reçoit jamais le coût d'achat (prixAchat).

    private static final Gson GSON = new Gson();

    /**
     * Projection minimale d'un produit pour la caisse : juste ce qu'il faut pour
     * ajouter une ligne. Exclut volontairement {@code prixAchat} (coût réservé au
     * Gérant, cf. issue #18).
     */
    public record CaisseProduit(Long id, String nom, BigDecimal prixUnitaire, Integer quantiteStock) {
        static CaisseProduit from(ProduitDto p) {
            return new CaisseProduit(p.getId(), p.getNom(), p.getPrixUnitaire(), p.getQuantiteStock());
        }
    }

    /**
     * Autocomplétion clavier du champ de scan : recherche de produits par nom.
     */
    @GetMapping(value = "/api/recherche", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> rechercheApi(@RequestParam(name = "q", required = false) String q) {
        List<CaisseProduit> res = produitService.rechercher(q, 10).stream()
                .map(CaisseProduit::from)
                .toList();
        return ResponseEntity.ok(GSON.toJson(res));
    }

    /**
     * Résolution d'un produit par identifiant = valeur encodée dans le code-barres
     * (Code 128, issue #5). Scanné dans le champ caisse, l'id est envoyé ici et la
     * ligne correspondante est ajoutée côté client. 404 si l'id est inconnu.
     */
    @GetMapping(value = "/api/produit/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> produitApi(@PathVariable(name = "id") Long id) {
        return produitService.findById(id)
                .map(p -> ResponseEntity.ok(GSON.toJson(CaisseProduit.from(p))))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("{\"error\":\"Produit introuvable\"}"));
    }
}
