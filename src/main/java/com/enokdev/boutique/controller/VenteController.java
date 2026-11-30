package com.enokdev.boutique.controller;

import com.enokdev.boutique.dto.LivraisonDto;
import com.enokdev.boutique.dto.LivraisonResponse;
import com.enokdev.boutique.dto.UtilisateurDto;
import com.enokdev.boutique.dto.VenteDto;
import com.enokdev.boutique.dto.VenteResponse;
import com.enokdev.boutique.model.MoyenPaiement;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.service.FacturePartage;
import com.enokdev.boutique.service.PaiementService;
import com.enokdev.boutique.service.ProduitService;
import com.enokdev.boutique.service.TicketService;
import com.enokdev.boutique.service.UtilisateurService;
import com.enokdev.boutique.service.VenteService;
import com.enokdev.boutique.utils.SessionVendeur;
import com.enokdev.boutique.utils.RequiredPermission;
import com.enokdev.boutique.utils.RequiredRole;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;


@Controller
@RequestMapping("/ventes")
@RequiredArgsConstructor

public class VenteController {

    private final VenteService venteService;
    private final ProduitService produitService;
    private final TicketService ticketService;
    private final PaiementService paiementService;
    private final UtilisateurService utilisateurService;
    Logger log = LogManager.getLogger();

    @GetMapping
    public String listeVentes(Model model,
                              @RequestParam(required = false ,name = "dateDebut") LocalDate dateDebut,
                              @RequestParam(required = false,name = "dateFin") LocalDate dateFin) {
        if (dateDebut != null && dateFin != null) {

            LocalDateTime debut = dateDebut.atStartOfDay();

            LocalDateTime fin = dateFin.atTime(23, 59, 59);
            model.addAttribute("ventes", venteService.getVentesParPeriode(debut, fin));
        } else {
            model.addAttribute("ventes", venteService.getAllVentes());
        }
        return "ventes/liste";
    }

    @GetMapping("/nouvelle")
    public String nouvelleVenteForm(Model model) {
        model.addAttribute("vente", new VenteDto());
        model.addAttribute("produits", produitService.getAllProduits());
        return "ventes/form";
    }

    /**
     * Changement rapide de vendeur par code PIN (issue #8 — F13). Depuis la
     * caisse, un vendeur reprend la main en saisissant son seul PIN : la session
     * est réétablie sur son compte, si bien que les ventes créées ensuite lui
     * sont attribuées (l'attribution lit {@code session.userId}). L'endpoint est
     * hors {@code /auth} : l'intercepteur d'authentification exige donc une
     * session déjà ouverte pour l'appeler.
     */
    /** Anti-force brute de la bascule par PIN : limite les essais par session. */
    private static final String ATTR_TENTATIVES_PIN = "switchVendeurTentatives";
    private static final String ATTR_BLOCAGE_PIN = "switchVendeurBlocageJusqu";
    private static final int MAX_TENTATIVES_PIN = 5;
    private static final long BLOCAGE_PIN_MS = 5 * 60 * 1000L;

    @PostMapping("/switch-vendeur")
    public String changerVendeur(@RequestParam(name = "pin") String pin,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        // Verrou temporaire après trop d'essais erronés : évite qu'un utilisateur
        // connecté ne force le PIN d'un autre (p. ex. pour acquérir un rôle plus élevé).
        Long blocageJusqu = (Long) session.getAttribute(ATTR_BLOCAGE_PIN);
        long maintenant = System.currentTimeMillis();
        if (blocageJusqu != null && maintenant < blocageJusqu) {
            long secondes = (blocageJusqu - maintenant) / 1000 + 1;
            redirectAttributes.addFlashAttribute("error",
                    "Trop de tentatives. Réessayez dans " + secondes + " seconde(s).");
            return "redirect:/ventes/nouvelle";
        }

        Long ancienUserId = (Long) session.getAttribute(SessionVendeur.USER_ID);
        try {
            UtilisateurDto vendeur = utilisateurService.authentifierParPin(pin);
            SessionVendeur.etablir(session::setAttribute, vendeur);
            // Réinitialise le compteur d'essais après une bascule réussie.
            session.removeAttribute(ATTR_TENTATIVES_PIN);
            session.removeAttribute(ATTR_BLOCAGE_PIN);
            // Traçabilité de l'attribution (jamais le PIN, uniquement les ids).
            log.info("Bascule de vendeur à la caisse : userId {} -> {}", ancienUserId, vendeur.getId());
            redirectAttributes.addFlashAttribute("success",
                    "Caisse reprise par " + vendeur.getPrenom() + " " + vendeur.getNom());
        } catch (RuntimeException e) {
            int tentatives = incrementerTentatives(session);
            if (tentatives >= MAX_TENTATIVES_PIN) {
                session.setAttribute(ATTR_BLOCAGE_PIN, maintenant + BLOCAGE_PIN_MS);
                session.removeAttribute(ATTR_TENTATIVES_PIN);
                log.warn("Bascule de vendeur verrouillée après {} tentatives (userId {})",
                        tentatives, ancienUserId);
            }
            redirectAttributes.addFlashAttribute("error",
                    "Changement de vendeur impossible : " + e.getMessage());
        }
        return "redirect:/ventes/nouvelle";
    }

    private int incrementerTentatives(HttpSession session) {
        Integer tentatives = (Integer) session.getAttribute(ATTR_TENTATIVES_PIN);
        int valeur = (tentatives == null ? 0 : tentatives) + 1;
        session.setAttribute(ATTR_TENTATIVES_PIN, valeur);
        return valeur;
    }

    @RequiredPermission("VENTE_CREER")
    @RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
    @PostMapping("/nouvelle")

    public String ajouterVente(@Valid @ModelAttribute("vente") VenteDto venteDto,
                               BindingResult result,
                               HttpSession session,
                               RedirectAttributes redirectAttributes,
                               Model model) {
        log.info("Réception d'une nouvelle vente");

        if (result.hasErrors()) {
            log.warn("Erreurs de validation: {}", result.getAllErrors());
            return "ventes/form";
        }

        try {
            // Récupérer l'ID de l'utilisateur de la session
            Long userId = (Long) session.getAttribute("userId");
            if (userId == null) {
                throw new IllegalStateException("Utilisateur non connecté");
            }
            venteDto.setUtilisateurId(userId);
            log.info("UserId récupéré de la session: {}", userId);

            // Sauvegarder la vente
            VenteDto savedVente = venteService.save(venteDto);
            log.info("Vente sauvegardée avec succès, ID: {}", savedVente.getId());

            redirectAttributes.addFlashAttribute("success", "Vente enregistrée avec succès");
            return "redirect:/ventes";
        } catch (Exception e) {
            log.error("Erreur lors de l'enregistrement de la vente", e);
            model.addAttribute("error", "Erreur lors de l'enregistrement de la vente: " + e.getMessage());
            model.addAttribute("produits", produitService.getAllProduits());
            return "ventes/form";
        }
    }

    @GetMapping("/{id}")
    public String detailVente(@PathVariable(name = "id") Long id, Model model) {
        try {
            VenteResponse vente = venteService.getVenteById(id);
            model.addAttribute("vente", vente);

            // Facture PDF partageable (issue #14 — F6) : lien WhatsApp pré-rempli
            // (récapitulatif de la facture, texte encodé côté serveur). Rien n'est
            // envoyé : la vue ouvre simplement wa.me dans un nouvel onglet. Le PDF
            // lui-même se partage via le bouton de téléchargement puis le partage
            // natif de WhatsApp (l'endpoint PDF est protégé par la session).
            model.addAttribute("whatsappUrl", construireLienWhatsapp(vente));

            log.info("Détails de la vente ID: {}", id);
            return "ventes/detail";
        } catch (Exception e) {
            log.error("Erreur lors de l'affichage du détail de la vente ID: {}", id, e);
            return "redirect:/ventes";
        }
    }

    /**
     * Lien {@code https://wa.me/...} pré-rempli pour partager la facture
     * (issue #14 — F6), délégué à {@link FacturePartage}.
     */
    private String construireLienWhatsapp(VenteResponse vente) {
        String numero = vente.getNumeroFacture() != null && !vente.getNumeroFacture().isBlank()
                ? vente.getNumeroFacture()
                : "#" + vente.getId();
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.FRENCH);
        nf.setMaximumFractionDigits(0);
        String total = (vente.getMontantTotal() != null ? nf.format(vente.getMontantTotal()) : "0")
                .replace(' ', ' ').replace(' ', ' ') + " FCFA";

        return FacturePartage.lienWhatsapp("BOUTIQUE", numero, total,
                vente.getStatutLibelle(), vente.getClientTelephone());
    }

    @GetMapping("/ticket/{id}")
    public void imprimerTicket(@PathVariable(name = "id") Long id, HttpServletResponse response) {
        try {
            VenteResponse vente = venteService.getVenteById(id);
            byte[] ticket = ticketService.generateTicket(vente);


            response.setContentType("text/plain");

            response.setCharacterEncoding("UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename=ticket-" + id + ".txt");
            response.getOutputStream().write(ticket);
        } catch (Exception e) {
            // Gérer l'erreur
        }
    }
    @GetMapping("/editer/{id}")
    public String editerVenteForm(@PathVariable(name = "id") Long id, Model model) {
        try {

            VenteResponse vente = venteService.getVenteById(id);
            model.addAttribute("vente", vente);
            model.addAttribute("produits", produitService.getAllProduits());
            model.addAttribute("isEdition", true);

            return "ventes/form";
        } catch (Exception e) {
            return "redirect:/ventes/liste";
        }
    }

    @PostMapping("/editer/{id}")
    public String editerVente(@PathVariable(name = "id") Long id,
                                  @Valid @ModelAttribute("vente") VenteDto venteDto,
                                  BindingResult result,
                                  HttpSession session,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("produits", produitService.getAllProduits());
            return "ventes/form";
        }

        try {
            Long userId = (Long) session.getAttribute("userId");
            venteDto.setUtilisateurId(userId);
            venteDto.setDateVente(LocalDateTime.now());

            VenteDto saved = venteService.update(venteDto);
            redirectAttributes.addFlashAttribute("success", "Vente enregistrée avec succès");

            return "redirect:/ventes/" + saved.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Erreur lors de la mise à jour de la Vente");
            return "redirect:/ventes/editer/" + id;
        }
    }

    /**
     * Encaisse un versement sur une vente à crédit / partielle (issue #15 — F8).
     */
    @PostMapping("/{id}/paiements")
    @RequiredPermission("PAIEMENT_ENCAISSER")
    @RequiredRole({Utilisateur.Role.VENDEUR, Utilisateur.Role.ADMIN})
    public String encaisserVersement(@PathVariable(name = "id") Long id,
                                     @RequestParam(name = "montant") BigDecimal montant,
                                     @RequestParam(name = "moyenPaiement", required = false) String moyenPaiement,
                                     @RequestParam(name = "reference", required = false) String reference,
                                     RedirectAttributes redirectAttributes) {
        try {
            MoyenPaiement moyen = parseMoyen(moyenPaiement);
            paiementService.enregistrerVersement(id, montant, moyen, reference);
            redirectAttributes.addFlashAttribute("success", "Versement enregistré avec succès");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("Erreur lors de l'encaissement du versement", e);
            redirectAttributes.addFlashAttribute("error", "Erreur lors de l'encaissement du versement");
        }
        return "redirect:/ventes/" + id;
    }

    private static MoyenPaiement parseMoyen(String nom) {
        if (nom == null || nom.isBlank()) {
            return MoyenPaiement.ESPECES;
        }
        try {
            return MoyenPaiement.valueOf(nom.trim());
        } catch (IllegalArgumentException e) {
            return MoyenPaiement.ESPECES;
        }
    }

    @GetMapping("/api/stats")
    @ResponseBody
    public ResponseEntity<List<VenteResponse>> getVentesStats(
            @RequestParam(name = "dateDebut") LocalDate dateDebut,
            @RequestParam(name = "dateFin") LocalDate dateFin,
            HttpSession session) {
        LocalDateTime debut = dateDebut.atStartOfDay();
        LocalDateTime fin = dateFin.atTime(23, 59, 59);
        List<VenteResponse> ventes = venteService.getVentesParPeriode(debut, fin);

        // Le coût d'achat (et donc la marge déductible) est réservé au Gérant (ADMIN).
        // On le masque sur cette réponse JSON pour tout autre rôle (issue #18 — F11),
        // comme le fait déjà le tableau de bord pour les alertes de stock.
        if (!Utilisateur.Role.ADMIN.equals(session.getAttribute("userRole"))) {
            masquerCoutAchat(ventes);
        }
        return ResponseEntity.ok(ventes);
    }

    /**
     * Efface le coût d'achat ({@code prixAchat}) porté par le produit de chaque
     * ligne de vente, afin qu'il ne fuite pas vers un rôle non-Gérant via le JSON.
     */
    private void masquerCoutAchat(List<VenteResponse> ventes) {
        if (ventes == null) {
            return;
        }
        for (VenteResponse vente : ventes) {
            if (vente.getLignesVente() == null) {
                continue;
            }
            vente.getLignesVente().forEach(ligne -> {
                if (ligne.getProduit() != null) {
                    ligne.getProduit().setPrixAchat(null);
                }
            });
        }
    }

    @RequiredPermission("VENTE_SUPPRIMER")
    @RequiredRole({Utilisateur.Role.ADMIN, Utilisateur.Role.GESTIONNAIRE_STOCK})
    @PostMapping("/delete/{id}")
    public String supprimerVente(@PathVariable(name = "id") Long id,
                                     RedirectAttributes redirectAttributes) {
        try {
            var  vente = venteService.getVenteById(id);
            if (vente != null) {
                venteService.deleteVente(id);
            }
            redirectAttributes.addFlashAttribute("success",
                    "Vente supprimé avec succès");
        } catch (EntityNotFoundException e) {
            redirectAttributes.addFlashAttribute("error",
                    "Vente non trouvé");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Erreur lors de la suppression: " + e.getMessage());
        }
        return "redirect:/ventes";
    }
}

