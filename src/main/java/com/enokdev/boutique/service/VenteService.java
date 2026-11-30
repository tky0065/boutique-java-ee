package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.*;
import com.enokdev.boutique.mapper.ProduitMapper;

import com.enokdev.boutique.model.Client;
import com.enokdev.boutique.model.LigneVente;
import com.enokdev.boutique.model.MoyenPaiement;
import com.enokdev.boutique.model.Paiement;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.StatutVente;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.model.Vente;

import com.enokdev.boutique.repository.ClientRepository;
import com.enokdev.boutique.repository.PaiementRepository;
import com.enokdev.boutique.repository.UtilisateurRepository;
import com.enokdev.boutique.repository.VenteRepository;
import jakarta.persistence.EntityNotFoundException;


import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;


@Service
@Transactional
@RequiredArgsConstructor

public class VenteService {

    private final VenteRepository venteRepository;
    private final ProduitService produitService;
    private final UtilisateurRepository utilisateurRepository;
    private final ClientRepository clientRepository;
    private final NumeroFactureService numeroFactureService;
    private final PaiementRepository paiementRepository;
   private final  Logger log = LogManager.getLogger();
    private final ProduitMapper produitMapper;

    /** Libellé des ventes sans client enregistré (client de passage anonyme). */
    public static final String CLIENT_DE_PASSAGE = "Client de passage";

    /**
     * Rattache (ou détache) le client enregistré à la vente selon le DTO, et
     * synchronise l'instantané {@code nomClient} (issue #7 — F7).
     *
     * <p>Si {@code clientId} est fourni, on attache la fiche et {@code nomClient}
     * devient le nom du client. Sinon, le client est détaché et {@code nomClient}
     * reste le texte libre saisi (client de passage), avec repli sur un libellé
     * par défaut s'il est vide (la colonne est non-nulle).</p>
     */
    private void appliquerClient(Vente vente, VenteDto venteDto) {
        if (venteDto.getClientId() != null) {
            Client client = clientRepository.findById(venteDto.getClientId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Client non trouvé: " + venteDto.getClientId()));
            vente.setClient(client);
            vente.setNomClient(client.getNom());
        } else {
            vente.setClient(null);
            String nom = venteDto.getNomClient();
            vente.setNomClient((nom == null || nom.trim().isEmpty()) ? CLIENT_DE_PASSAGE : nom);
        }
    }

    /**
     * Prix de vente effectif d'une ligne (issue #13 — F5, remise au clavier).
     *
     * <p>À la caisse, le prix unitaire est modifiable pour appliquer une remise.
     * On respecte le prix soumis, borné à [0, prix catalogue] : une remise ne peut
     * que diminuer le prix (jamais le majorer au-delà du tarif), et reste positive.
     * {@code null} ou absence de valeur => prix catalogue (aucune remise).</p>
     */
    static BigDecimal prixLigneEffectif(BigDecimal demande, BigDecimal catalogue) {
        if (demande == null) {
            return catalogue;
        }
        if (demande.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return demande.compareTo(catalogue) > 0 ? catalogue : demande;
    }

    /** Borne le montant versé à [0, total] ; {@code null} => total (payé comptant). */
    private static BigDecimal bornerMontantVerse(BigDecimal demande, BigDecimal total) {
        if (demande == null) {
            return total;
        }
        if (demande.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return demande.compareTo(total) > 0 ? total : demande;
    }

    /** Parse le moyen de paiement (nom d'enum) ; défaut ESPECES si absent/invalide. */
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

    /** Crée et persiste un paiement rattaché à la vente. */
    private void enregistrerPaiement(Vente vente, BigDecimal montant, MoyenPaiement moyen, String reference) {
        paiementRepository.save(Paiement.builder()
                .vente(vente)
                .montant(montant)
                .datePaiement(LocalDateTime.now())
                .moyenPaiement(moyen)
                .reference(reference == null || reference.isBlank() ? null : reference.trim())
                .build());
    }

    public List<VenteResponse> getAllVentes() {
        return venteRepository.findAll().stream()
                .map(this::toVenteResponse)
                .collect(Collectors.toList());
    }

    public VenteResponse getVenteById(Long id) {
        return venteRepository.findById(id)
                .map(this::toVenteResponse)
                .orElseThrow(() -> new EntityNotFoundException("Vente non trouvée avec l'ID : " + id));
    }
    @Transactional
    public VenteDto save(VenteDto venteDto) {
        log.info("Début de la sauvegarde de la vente");

                log.info("VenteDto reçu: {}", venteDto);

        try {
            // 1. Vérification des données
            if (venteDto.getLignesVente() == null || venteDto.getLignesVente().isEmpty()) {
                log.error("Tentative de sauvegarde d'une vente sans lignes");
                throw new IllegalArgumentException("La vente doit contenir au moins une ligne");
            }

            // 2. Création de la vente
            Vente vente = new Vente();
            vente.setDateVente(LocalDateTime.now());

            // 3. Récupération et association de l'utilisateur
            log.info("Recherche de l'utilisateur ID: {}", venteDto.getUtilisateurId());
            Utilisateur utilisateur = utilisateurRepository.findById(venteDto.getUtilisateurId())
                    .orElseThrow(() -> new EntityNotFoundException("Utilisateur non trouvé: " + venteDto.getUtilisateurId()));
            vente.setUtilisateur(utilisateur);

            // 4. Traitement des lignes de vente
            BigDecimal montantTotal = BigDecimal.ZERO;
            log.info("Traitement de {} lignes de vente", venteDto.getLignesVente().size());

            for (LigneVenteDto ligneDto : venteDto.getLignesVente()) {
                log.info("Traitement de la ligne pour le produit ID: {}", ligneDto.getProduitId());

                // Récupération du produit
                Produit produit = produitService.findById(ligneDto.getProduitId()).map(produitMapper::toEntity)
                        .orElseThrow(() -> new EntityNotFoundException("Produit non trouvé: " + ligneDto.getProduitId()));

                // Vérification du stock
                if (produit.getQuantiteStock() < ligneDto.getQuantite()) {
                    throw new IllegalStateException("Stock insuffisant pour le produit: " + produit.getNom());
                }

                // Création de la ligne de vente. Le prix unitaire soumis (remise
                // éventuelle saisie à la caisse — issue #13) est respecté, borné à
                // [0, prix catalogue].
                BigDecimal prixUnitaire = prixLigneEffectif(ligneDto.getPrixUnitaire(), produit.getPrixUnitaire());
                LigneVente ligneVente = new LigneVente();
                ligneVente.setProduit(produit);
                ligneVente.setQuantite(ligneDto.getQuantite());
                ligneVente.setPrixUnitaire(prixUnitaire);
                ligneVente.setMontantTotal(prixUnitaire.multiply(BigDecimal.valueOf(ligneDto.getQuantite())));
                // Numéros de série saisis (optionnels, issue #17 — F2 SAV).
                ligneVente.setNumerosSerie(
                        NumeroSerieParser.parser(ligneDto.getNumerosSerieSaisie(), ligneDto.getQuantite()));

                vente.addLigneVente(ligneVente);
                montantTotal = montantTotal.add(ligneVente.getMontantTotal());

                // Mise à jour du stock. On repart du produit complet (via le mapper)
                // pour ne perdre aucun champ au merge : coût d'achat, durée de
                // garantie (issue #17), etc.
                produit.setQuantiteStock(produit.getQuantiteStock() - ligneDto.getQuantite());
                produitService.saveProduit(produitMapper.toDto(produit));
            }

            vente.setMontantTotal(montantTotal);
            appliquerClient(vente, venteDto);
            log.info("Montant total calculé: {}", montantTotal);

            // 4bis. Attribution atomique du numéro de facture à la validation
            // (issue #6 — F4). Dans la même transaction, sous verrou : séquence
            // continue, sans trou, remise à zéro chaque année.
            String numeroFacture = numeroFactureService.attribuerProchainNumero();
            vente.setNumeroFacture(numeroFacture);
            log.info("Numéro de facture attribué: {}", numeroFacture);

            // 5. Règlement initial (issue #15 — F8) : montant payé à la caisse,
            // borné à [0, total] ; défaut = total (vente payée comptant).
            BigDecimal montantVerse = bornerMontantVerse(venteDto.getMontantPaye(), montantTotal);
            // Une vente non entièrement réglée doit être rattachée à un client
            // enregistré, sinon la créance n'est attribuable à personne (issue #15).
            if (montantVerse.compareTo(montantTotal) < 0 && vente.getClient() == null) {
                throw new IllegalArgumentException(
                        "Un client enregistré est requis pour une vente à crédit ou partielle.");
            }
            vente.setMontantPaye(montantVerse);
            vente.setStatut(PaiementCalculator.statut(montantTotal, montantVerse));

            // 6. Sauvegarde de la vente
            log.info("Sauvegarde de la vente en base de données...");
            Vente venteSauvegardee = venteRepository.save(vente);
            log.info("Vente sauvegardée avec succès, ID: {}", venteSauvegardee.getId());

            // 7. Trace du versement initial (si > 0) dans l'historique des paiements.
            if (montantVerse.signum() > 0) {
                enregistrerPaiement(venteSauvegardee, montantVerse,
                        parseMoyen(venteDto.getMoyenPaiement()), venteDto.getReference());
            }

            return toDto(venteSauvegardee);

        } catch (Exception e) {
            log.error("Erreur lors de la sauvegarde de la vente", e);
            throw new RuntimeException("Erreur lors de la sauvegarde de la vente: " + e.getMessage(), e);
        }
    }

    @Transactional
    public VenteDto update(VenteDto venteDto) {
        log.info("Début de la mise à jour de la vente ID: {}", venteDto.getId());

        try {
            // 1. Vérification des données
            if (venteDto.getLignesVente() == null || venteDto.getLignesVente().isEmpty()) {
                log.error("Tentative de mise à jour d'une vente sans lignes");
                throw new IllegalArgumentException("La vente doit contenir au moins une ligne");
            }

            // 2. Récupération de la vente existante
            Vente vente = venteRepository.findById(venteDto.getId())
                    .orElseThrow(() -> new EntityNotFoundException("Vente non trouvée avec l'ID : " + venteDto.getId()));

            // 3. Récupération de l'utilisateur
            log.info("Recherche de l'utilisateur ID: {}", venteDto.getUtilisateurId());
            Utilisateur utilisateur = utilisateurRepository.findById(venteDto.getUtilisateurId())
                    .orElseThrow(() -> new EntityNotFoundException("Utilisateur non trouvé: " + venteDto.getUtilisateurId()));
            vente.setUtilisateur(utilisateur);

            // 4. Gestion des anciennes lignes
            // Restaurer le stock pour les anciennes lignes
            for (LigneVente ancienneLigne : vente.getLignesVente()) {
                Produit produit = ancienneLigne.getProduit();
                produit.setQuantiteStock(produit.getQuantiteStock() + ancienneLigne.getQuantite());
                produitService.saveProduit(produitMapper.toDto(produit));
                log.info("Stock restauré pour le produit {}: +{}", produit.getNom(), ancienneLigne.getQuantite());
            }

            // Supprimer toutes les anciennes lignes
            vente.getLignesVente().clear();
            log.info("Anciennes lignes de vente supprimées");

            // 5. Traitement des nouvelles lignes
            BigDecimal montantTotal = BigDecimal.ZERO;
            log.info("Traitement de {} nouvelles lignes de vente", venteDto.getLignesVente().size());

            for (LigneVenteDto ligneDto : venteDto.getLignesVente()) {
                log.info("Traitement de la ligne pour le produit ID: {}", ligneDto.getProduitId());

                // Récupération du produit
                Produit produit = produitService.findById(ligneDto.getProduitId()).map(produitMapper::toEntity)
                        .orElseThrow(() -> new EntityNotFoundException("Produit non trouvé: " + ligneDto.getProduitId()));

                // Vérification du stock
                if (produit.getQuantiteStock() < ligneDto.getQuantite()) {
                    log.error("Stock insuffisant pour le produit {} : disponible={}, demandé={}",
                            produit.getNom(), produit.getQuantiteStock(), ligneDto.getQuantite());
                    throw new IllegalStateException("Stock insuffisant pour le produit: " + produit.getNom());
                }

                // Création de la nouvelle ligne. Prix unitaire soumis respecté
                // (remise éventuelle — issue #13), borné à [0, prix catalogue].
                BigDecimal prixUnitaire = prixLigneEffectif(ligneDto.getPrixUnitaire(), produit.getPrixUnitaire());
                LigneVente nouvelleLigne = new LigneVente();
                nouvelleLigne.setProduit(produit);
                nouvelleLigne.setVente(vente);
                nouvelleLigne.setQuantite(ligneDto.getQuantite());
                nouvelleLigne.setPrixUnitaire(prixUnitaire);
                nouvelleLigne.setMontantTotal(prixUnitaire.multiply(BigDecimal.valueOf(ligneDto.getQuantite())));
                // Numéros de série saisis (optionnels, issue #17 — F2 SAV).
                nouvelleLigne.setNumerosSerie(
                        NumeroSerieParser.parser(ligneDto.getNumerosSerieSaisie(), ligneDto.getQuantite()));

                vente.getLignesVente().add(nouvelleLigne);
                montantTotal = montantTotal.add(nouvelleLigne.getMontantTotal());

                // Mise à jour du stock. On repart du produit complet (via le mapper)
                // pour ne perdre aucun champ au merge : coût d'achat, durée de
                // garantie (issue #17), etc.
                produit.setQuantiteStock(produit.getQuantiteStock() - ligneDto.getQuantite());
                produitService.saveProduit(produitMapper.toDto(produit));

                log.info("Stock mis à jour pour le produit {}: -{}", produit.getNom(), ligneDto.getQuantite());
            }

            // 6. Mise à jour des informations de la vente
            vente.setMontantTotal(montantTotal);
            appliquerClient(vente, venteDto);
            // Les versements déjà encaissés sont préservés : seul le statut est
            // recalculé en fonction du nouveau total (issue #15 — F8).
            if (vente.getMontantPaye() == null) {
                vente.setMontantPaye(BigDecimal.ZERO);
            }
            vente.setStatut(PaiementCalculator.statut(montantTotal, vente.getMontantPaye()));
            log.info("Montant total calculé: {}", montantTotal);

            // 7. Sauvegarde de la vente modifiée
            log.info("Sauvegarde de la vente modifiée en base de données...");
            Vente venteSauvegardee = venteRepository.save(vente);
            log.info("Vente mise à jour avec succès, ID: {}", venteSauvegardee.getId());

            return toDto(venteSauvegardee);

        } catch (Exception e) {
            log.error("Erreur lors de la mise à jour de la vente", e);
            throw new RuntimeException("Erreur lors de la mise à jour de la vente: " + e.getMessage(), e);
        }
    }
    // Méthode de mapping de Vente vers VenteDto
    private VenteDto toDto(Vente vente) {
        VenteDto dto = new VenteDto();
        dto.setId(vente.getId());
        dto.setNumeroFacture(vente.getNumeroFacture());
        dto.setNomClient(vente.getNomClient());
        dto.setClientId(vente.getClient() != null ? vente.getClient().getId() : null);
        dto.setMontantTotal(vente.getMontantTotal());
        dto.setUtilisateurId(vente.getUtilisateur().getId());

        // Mapping des lignes de vente
        List<LigneVenteDto> lignesDto = vente.getLignesVente().stream()
                .map(this::toLigneVenteDto)
                .collect(Collectors.toList());
        dto.setLignesVente(lignesDto);

        return dto;
    }

    // Méthode de mapping de LigneVente vers LigneVenteDto
    private LigneVenteDto toLigneVenteDto(LigneVente ligneVente) {
        LigneVenteDto dto = new LigneVenteDto();
        dto.setId(ligneVente.getId());
        dto.setProduit(produitMapper.toDto(ligneVente.getProduit()));
        dto.setProduitId(ligneVente.getProduit().getId());
        dto.setQuantite(ligneVente.getQuantite());
        dto.setPrixUnitaire(ligneVente.getPrixUnitaire());
        dto.setMontantTotal(ligneVente.getMontantTotal());
        // Numéros de série (issue #17 — F2 SAV) : liste pour l'affichage, texte
        // (un par ligne) pour la relecture au formulaire d'édition.
        List<String> numerosSerie = ligneVente.getNumerosSerie() != null
                ? new ArrayList<>(ligneVente.getNumerosSerie())
                : new ArrayList<>();
        dto.setNumerosSerie(numerosSerie);
        dto.setNumerosSerieSaisie(String.join("\n", numerosSerie));
        return dto;
    }

    // Méthode de mapping de VenteDto vers Vente
    private Vente toEntity(VenteDto dto) {
        Vente vente = new Vente();
        vente.setId(dto.getId());
        vente.setNomClient(dto.getNomClient());
        vente.setDateVente(dto.getDateVente());
        vente.setMontantTotal(dto.getMontantTotal());

        if (dto.getClientId() != null) {
            clientRepository.findById(dto.getClientId()).ifPresent(vente::setClient);
        }

        if (dto.getUtilisateurId() != null) {
            Utilisateur utilisateur = utilisateurRepository.findById(dto.getUtilisateurId())
                    .orElseThrow(() -> new EntityNotFoundException("Utilisateur non trouvé"));
            vente.setUtilisateur(utilisateur);
        }

        return vente;
    }


    /** Ventes non soldées d'un client (reste dû > 0), pour l'affichage des créances. */
    @Transactional(readOnly = true)
    public List<VenteResponse> getVentesNonSoldeesParClient(Long clientId) {
        return venteRepository.findByClientId(clientId).stream()
                .map(this::toVenteResponse)
                .filter(r -> r.getResteDu() != null && r.getResteDu().signum() > 0)
                .collect(Collectors.toList());
    }

    public List<VenteResponse> getVentesParPeriode(LocalDateTime debut, LocalDateTime fin) {
        return venteRepository.findByDateVenteBetween(debut, fin).stream()
                .map(this::toVenteResponse)
                .collect(Collectors.toList());
    }
    public BigDecimal getTotalVentesParPeriode(LocalDateTime debut, LocalDateTime fin) {
        BigDecimal total = venteRepository.getTotalVentesParPeriode(debut, fin);
        log.info("Total des ventes pour la période {} - {} : {}", debut, fin, total);
        return total != null ? total : BigDecimal.ZERO;
    }

    /**
     * Marge (bénéfice) réelle d'une période = somme sur les lignes de vente de
     * (prix de vente - coût d'achat) * quantité. Information réservée au Gérant.
     */
    @Transactional(readOnly = true)
    public BigDecimal calculerMargeParPeriode(LocalDateTime debut, LocalDateTime fin) {
        BigDecimal marge = MargeCalculator.margePeriode(
                venteRepository.findByDateVenteBetween(debut, fin));
        log.info("Marge calculée pour la période {} - {} : {}", debut, fin, marge);
        return marge;
    }
    private VenteResponse toVenteResponse(Vente vente) {
        VenteResponse response = new VenteResponse();
        response.setId(vente.getId());
        response.setNumeroFacture(vente.getNumeroFacture());
        response.setDateVente(vente.getDateVente());
        response.setDateVenteFormatted(
                vente.getDateVente().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        );
        response.setMontantTotal(vente.getMontantTotal());
        response.setNomClient(vente.getNomClient());
        if (vente.getClient() != null) {
            response.setClientId(vente.getClient().getId());
            response.setClientTelephone(vente.getClient().getTelephone());
        }
        response.setUtilisateurNomComplet(vente.getUtilisateur().getNom() + " " + vente.getUtilisateur().getPrenom());

        // Règlement (issue #15 — F8)
        BigDecimal montantPaye = vente.getMontantPaye() != null ? vente.getMontantPaye() : BigDecimal.ZERO;
        StatutVente statut = vente.getStatut() != null
                ? vente.getStatut()
                : PaiementCalculator.statut(vente.getMontantTotal(), montantPaye);
        response.setMontantPaye(montantPaye);
        response.setResteDu(PaiementCalculator.resteDu(vente.getMontantTotal(), montantPaye));
        response.setStatut(statut.name());
        response.setStatutLibelle(statut.getLibelle());
        response.setPaiements(paiementRepository.findByVenteId(vente.getId()).stream()
                .map(this::toPaiementDto)
                .collect(Collectors.toList()));

        // Mapping des lignes de vente
        List<LigneVenteDto> lignesDto = vente.getLignesVente().stream()
                .map(this::toLigneVenteDto)
                .collect(Collectors.toList());
        response.setLignesVente(lignesDto);

        return response;
    }

    private PaiementDto toPaiementDto(Paiement p) {
        return PaiementDto.builder()
                .id(p.getId())
                .montant(p.getMontant())
                .datePaiementFormatted(p.getDatePaiement() != null
                        ? p.getDatePaiement().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                        : "")
                .moyenPaiement(p.getMoyenPaiement() != null ? p.getMoyenPaiement().name() : null)
                .moyenPaiementLibelle(p.getMoyenPaiement() != null ? p.getMoyenPaiement().getLibelle() : null)
                .reference(p.getReference())
                .build();
    }

    public List<Map> getTopProduitsVendus(LocalDateTime debutDateTime, LocalDateTime finDateTime, int i) {
        return venteRepository.findTopProduitsVendus(debutDateTime, finDateTime, i);
    }

    public Object getVentesQuotidiennes(LocalDateTime debut, LocalDateTime fin) {
        return venteRepository.findVentesQuotidiennes(debut, fin);
    }


    public List<VenteDetailDto> getVentesParProduit(Long produitId, LocalDateTime debut, LocalDateTime fin) {
        List<Object[]> resultats = venteRepository.findVentesParProduit(produitId, debut, fin);
        List<VenteDetailDto> ventes = new ArrayList<>();

        for (Object[] resultat : resultats) {
            VenteDetailDto vente = new VenteDetailDto();
            vente.setDateVente((LocalDateTime) resultat[0]);
            vente.setQuantite((Integer) resultat[1]);
            vente.setPrixUnitaire((BigDecimal) resultat[2]);
            vente.setMontantTotal((BigDecimal) resultat[3]);
            ventes.add(vente);
        }

        return ventes;
    }

    /**
     * Supprime une vente. Une facture déjà validée (dotée d'un
     * {@code numeroFacture}) ne peut pas être supprimée : cela créerait un trou
     * dans la séquence des numéros émis, ce que la numérotation sans rupture
     * (issue #6 — F4) interdit. Une vente numérotée doit être corrigée par un
     * avoir, pas effacée.
     */
    public void deleteVente(Long id) {
        venteRepository.findById(id).ifPresent(vente -> {
            if (vente.getNumeroFacture() != null) {
                throw new IllegalStateException(
                        "Impossible de supprimer une facture validée (" + vente.getNumeroFacture()
                                + ") : la séquence doit rester sans trou. Émettez un avoir à la place.");
            }
            // Supprime d'abord les paiements rattachés (FK) — issue #15.
            paiementRepository.deleteByVenteId(id);
            venteRepository.delete(vente);
        });
    }
}
