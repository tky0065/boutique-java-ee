package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.ClientDto;
import com.enokdev.boutique.dto.PageResponse;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.service.ClientService;
import com.enokdev.boutique.service.VenteService;
import com.enokdev.boutique.utils.RequiredPermission;
import com.enokdev.boutique.utils.RequiredRole;
import com.google.gson.Gson;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Annuaire clients : CRUD + recherche + API JSON pour la caisse (issue #7 — F7).
 *
 * <p>Lecture/recherche/création accessibles au VENDEUR et à l'ADMIN (la caisse
 * a besoin de chercher et créer vite). Édition/suppression réservées à l'ADMIN.</p>
 */
@Controller
@RequestMapping("/clients")
@RequiredArgsConstructor
@RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
@RequiredPermission("CLIENT_LIRE")
public class ClientController {

    private final ClientService clientService;
    private final VenteService venteService;

    @GetMapping
    public String listeClients(Model model,
                               @RequestParam(required = false, name = "search") String search,
                               @RequestParam(defaultValue = "0", name = "page") int page,
                               @RequestParam(defaultValue = "10", name = "size") int size) {
        PageResponse<ClientDto> clients = (search != null && !search.isEmpty())
                ? clientService.rechercherPagine(search, page, size)
                : clientService.getClientsPagines(page, size);

        model.addAttribute("clients", clients);
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("search", search);
        return "clients/liste";
    }

    @GetMapping("/nouveau")
    @RequiredPermission("CLIENT_CREER")
    public String nouveauClientForm(Model model) {
        model.addAttribute("client", new ClientDto());
        return "clients/form";
    }

    @PostMapping("/nouveau")
    @RequiredPermission("CLIENT_CREER")
    public String ajouterClient(@Valid @ModelAttribute("client") ClientDto clientDto,
                                BindingResult result,
                                RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "clients/form";
        }
        try {
            clientService.saveClient(clientDto);
            redirectAttributes.addFlashAttribute("success", "Client ajouté avec succès");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur lors de l'ajout du client");
        }
        return "redirect:/clients";
    }

    @GetMapping("/{id}")
    public String detailClient(@PathVariable(name = "id") Long id, Model model) {
        try {
            model.addAttribute("client", clientService.getClientById(id));
            // Créances du client (issue #15 — F8) : ventes non soldées + total dû.
            var ventesCreance = venteService.getVentesNonSoldeesParClient(id);
            var totalCreance = ventesCreance.stream()
                    .map(v -> v.getResteDu() != null ? v.getResteDu() : java.math.BigDecimal.ZERO)
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
            model.addAttribute("ventesCreance", ventesCreance);
            model.addAttribute("totalCreance", totalCreance);
            return "clients/detail";
        } catch (Exception e) {
            return "redirect:/clients";
        }
    }

    @GetMapping("/editer/{id}")
    @RequiredRole({Utilisateur.Role.ADMIN})
    @RequiredPermission("CLIENT_MODIFIER")
    public String editerClientForm(@PathVariable(name = "id") Long id, Model model) {
        try {
            model.addAttribute("client", clientService.getClientById(id));
            model.addAttribute("isEdition", true);
            return "clients/form";
        } catch (Exception e) {
            return "redirect:/clients";
        }
    }

    @PostMapping("/editer/{id}")
    @RequiredRole({Utilisateur.Role.ADMIN})
    @RequiredPermission("CLIENT_MODIFIER")
    public String editerClient(@PathVariable(name = "id") Long id,
                               @Valid @ModelAttribute("client") ClientDto clientDto,
                               BindingResult result,
                               RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "clients/form";
        }
        try {
            clientService.updateClient(id, clientDto);
            redirectAttributes.addFlashAttribute("success", "Client mis à jour avec succès");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur lors de la mise à jour du client");
        }
        return "redirect:/clients";
    }

    @PostMapping("/delete/{id}")
    @RequiredRole({Utilisateur.Role.ADMIN})
    @RequiredPermission("CLIENT_SUPPRIMER")
    public String supprimerClient(@PathVariable(name = "id") Long id,
                                  RedirectAttributes redirectAttributes) {
        try {
            clientService.deleteClient(id);
            redirectAttributes.addFlashAttribute("success", "Client supprimé avec succès");
        } catch (EntityNotFoundException e) {
            redirectAttributes.addFlashAttribute("error", "Client non trouvé");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Erreur lors de la suppression : " + e.getMessage());
        }
        return "redirect:/clients";
    }

    // --------------------------------------------------- API JSON (caisse)
    //
    // Le projet n'embarque pas Jackson (seulement Gson) : on sérialise donc
    // explicitement via Gson en renvoyant une chaîne JSON (StringHttpMessage
    // converter, toujours disponible), plutôt que de dépendre d'un convertisseur
    // de message absent. Les entrées passent par des paramètres de formulaire.

    private static final Gson GSON = new Gson();

    /**
     * Autocomplete de la caisse : recherche des clients par nom ou téléphone.
     */
    @GetMapping(value = "/api/recherche", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> rechercheApi(
            @RequestParam(name = "q", required = false) String q) {
        return ResponseEntity.ok(GSON.toJson(clientService.rechercher(q, 10)));
    }

    /**
     * Création rapide d'un client depuis la caisse (renvoie la fiche créée en JSON).
     */
    @PostMapping(value = "/api/creer", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    @RequiredPermission("CLIENT_CREER")
    public ResponseEntity<String> creerApi(
            @RequestParam(name = "nom") String nom,
            @RequestParam(name = "telephone", required = false) String telephone,
            @RequestParam(name = "quartier", required = false) String quartier,
            @RequestParam(name = "ville", required = false) String ville) {
        if (nom == null || nom.trim().length() < 2) {
            return ResponseEntity.badRequest()
                    .body("{\"error\":\"Le nom du client est obligatoire (2 caractères min.)\"}");
        }
        ClientDto cree = clientService.saveClient(ClientDto.builder()
                .nom(nom)
                .telephone(telephone)
                .quartier(quartier)
                .ville(ville)
                .build());
        return ResponseEntity.ok(GSON.toJson(cree));
    }
}
