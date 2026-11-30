package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.DevisDto;
import com.enokdev.boutique.dto.DevisResponse;
import com.enokdev.boutique.dto.LigneDevisDto;
import com.enokdev.boutique.dto.LigneVenteDto;
import com.enokdev.boutique.dto.ProduitDto;
import com.enokdev.boutique.dto.VenteDto;
import com.enokdev.boutique.model.Client;
import com.enokdev.boutique.model.Devis;
import com.enokdev.boutique.model.LigneDevis;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.StatutDevis;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.repository.ClientRepository;
import com.enokdev.boutique.repository.DevisRepository;
import com.enokdev.boutique.repository.UtilisateurRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Gestion des devis (issue #16 — F10).
 *
 * <p><strong>Un devis n'affecte ni le stock ni la comptabilité.</strong> Sa
 * création enregistre seulement une proposition de prix (lignes, client,
 * total) ; aucun produit n'est décrémenté et aucun numéro de facture n'est
 * attribué.</p>
 *
 * <p>La transformation en facture ({@link #transformerEnFacture}) <em>rejoue le
 * vrai parcours de vente</em> : elle construit un {@link VenteDto} à partir du
 * devis et délègue à {@link VenteService#save(VenteDto)}. C'est donc ce chemin,
 * et lui seul, qui décrémente le stock, attribue le numéro FAC (issue #6) et
 * fixe le statut de règlement (issue #15) — exactement comme une vente validée
 * normalement. Le devis passe ensuite définitivement à
 * {@link StatutDevis#TRANSFORME} et conserve le lien vers la facture produite.</p>
 */
@Service
@Transactional
@RequiredArgsConstructor
public class DevisService {

    private static final DateTimeFormatter DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final DevisRepository devisRepository;
    private final ProduitService produitService;
    private final ClientRepository clientRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final VenteService venteService;
    private final Logger log = LogManager.getLogger();

    /**
     * Crée et persiste un devis. Aucune incidence sur le stock : le prix de
     * chaque ligne est l'instantané du prix de vente courant du produit, mais la
     * quantité en stock n'est pas touchée.
     */
    public DevisResponse save(DevisDto dto) {
        if (dto.getLignesDevis() == null || dto.getLignesDevis().isEmpty()) {
            throw new IllegalArgumentException("Le devis doit contenir au moins une ligne");
        }

        Devis devis = new Devis();
        devis.setDateDevis(LocalDateTime.now());
        devis.setDateExpiration(dto.getDateExpiration());
        devis.setStatut(StatutDevis.EN_COURS);

        Utilisateur utilisateur = utilisateurRepository.findById(dto.getUtilisateurId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Utilisateur non trouvé: " + dto.getUtilisateurId()));
        devis.setUtilisateur(utilisateur);

        BigDecimal montantTotal = BigDecimal.ZERO;
        for (LigneDevisDto ligneDto : dto.getLignesDevis()) {
            if (ligneDto.getProduitId() == null) {
                throw new IllegalArgumentException("Chaque ligne du devis doit référencer un produit");
            }
            // Garde-fou serveur : une quantité nulle ou <= 0 est refusée. Sans
            // cela, une quantité négative traverserait la transformation
            // (VenteService ne la bloque pas) et augmenterait le stock.
            if (ligneDto.getQuantite() == null || ligneDto.getQuantite() < 1) {
                throw new IllegalArgumentException("La quantité de chaque ligne doit être d'au moins 1");
            }

            Produit produit = chargerProduit(ligneDto.getProduitId());

            LigneDevis ligne = new LigneDevis();
            // Associe l'entité Produit (rechargée) à la ligne — aucune
            // modification de stock n'est effectuée.
            ligne.setProduit(produit);
            ligne.setQuantite(ligneDto.getQuantite());
            ligne.setPrixUnitaire(produit.getPrixUnitaire());
            ligne.setMontantTotal(DevisCalculator.montantLigne(
                    produit.getPrixUnitaire(), ligneDto.getQuantite()));

            devis.addLigneDevis(ligne);
            montantTotal = montantTotal.add(ligne.getMontantTotal());
        }

        devis.setMontantTotal(montantTotal);
        appliquerClient(devis, dto);

        Devis sauvegarde = devisRepository.save(devis);
        log.info("Devis créé (sans impact stock), ID: {}, total: {}",
                sauvegarde.getId(), montantTotal);
        return toResponse(sauvegarde);
    }

    /** Recharge une copie de l'entité Produit pour l'associer à la ligne de devis. */
    private Produit chargerProduit(Long produitId) {
        return produitService.findById(produitId)
                .map(p -> Produit.builder()
                        .id(p.getId())
                        .nom(p.getNom())
                        .description(p.getDescription())
                        .prixUnitaire(p.getPrixUnitaire())
                        .prixAchat(p.getPrixAchat())
                        .quantiteStock(p.getQuantiteStock())
                        .seuilAlerte(p.getSeuilAlerte())
                        .build())
                .orElseThrow(() -> new EntityNotFoundException("Produit non trouvé: " + produitId));
    }

    @Transactional(readOnly = true)
    public List<DevisResponse> getAllDevis() {
        return devisRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DevisResponse getDevisById(Long id) {
        return devisRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new EntityNotFoundException("Devis non trouvé avec l'ID : " + id));
    }

    /**
     * Transforme un devis en facture en rejouant le vrai parcours de vente.
     *
     * @param devisId        le devis à transformer
     * @param montantPaye    montant réglé à la transformation (null = payé comptant)
     * @param moyenPaiement  moyen du règlement (nom de {@code MoyenPaiement})
     * @param reference      référence mobile money (facultative)
     * @param utilisateurId  caissier qui valide la transformation
     * @return la {@link VenteDto} de la facture créée (numérotée, stock décrémenté)
     */
    public VenteDto transformerEnFacture(Long devisId, BigDecimal montantPaye,
                                         String moyenPaiement, String reference,
                                         Long utilisateurId) {
        // Verrou pessimiste : deux transformations concurrentes du même devis
        // sont sérialisées, de sorte que la seconde relise le statut TRANSFORME
        // déjà posé par la première et soit refusée (pas de double facturation).
        Devis devis = devisRepository.findByIdForUpdate(devisId)
                .orElseThrow(() -> new EntityNotFoundException("Devis non trouvé avec l'ID : " + devisId));

        if (!DevisCalculator.estTransformable(devis.getStatut())) {
            throw new IllegalStateException(
                    "Ce devis a déjà été transformé en facture (" + devis.getNumeroFacture() + ").");
        }
        if (devis.getLignesDevis() == null || devis.getLignesDevis().isEmpty()) {
            throw new IllegalStateException("Un devis sans ligne ne peut pas être transformé.");
        }

        // Construit l'entrée du parcours de vente à partir du devis. C'est
        // VenteService.save qui, seul, décrémente le stock et attribue le FAC.
        List<LigneVenteDto> lignesVente = devis.getLignesDevis().stream()
                .map(l -> LigneVenteDto.builder()
                        .produitId(l.getProduit().getId())
                        .quantite(l.getQuantite())
                        .prixUnitaire(l.getPrixUnitaire())
                        .build())
                .collect(Collectors.toList());

        VenteDto venteDto = VenteDto.builder()
                .clientId(devis.getClient() != null ? devis.getClient().getId() : null)
                .nomClient(devis.getNomClient())
                .utilisateurId(utilisateurId != null ? utilisateurId
                        : (devis.getUtilisateur() != null ? devis.getUtilisateur().getId() : null))
                .lignesVente(lignesVente)
                .montantPaye(montantPaye)
                .moyenPaiement(moyenPaiement)
                .reference(reference)
                .build();

        VenteDto venteCreee = venteService.save(venteDto);

        devis.setStatut(StatutDevis.TRANSFORME);
        devis.setNumeroFacture(venteCreee.getNumeroFacture());
        devis.setVenteId(venteCreee.getId());
        devisRepository.save(devis);

        log.info("Devis {} transformé en facture {} (vente {})",
                devisId, venteCreee.getNumeroFacture(), venteCreee.getId());
        return venteCreee;
    }

    /**
     * Supprime un devis non transformé. Un devis déjà transformé est conservé :
     * il porte la trace de la facture émise et ne doit pas être effacé.
     */
    public void deleteDevis(Long id) {
        Devis devis = devisRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Devis non trouvé avec l'ID : " + id));
        if (devis.getStatut() == StatutDevis.TRANSFORME) {
            throw new IllegalStateException(
                    "Impossible de supprimer un devis déjà transformé en facture ("
                            + devis.getNumeroFacture() + ").");
        }
        devisRepository.delete(devis);
    }

    // ---------------------------------------------------------------- mapping

    private void appliquerClient(Devis devis, DevisDto dto) {
        if (dto.getClientId() != null) {
            Client client = clientRepository.findById(dto.getClientId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Client non trouvé: " + dto.getClientId()));
            devis.setClient(client);
            devis.setNomClient(client.getNom());
        } else {
            devis.setClient(null);
            String nom = dto.getNomClient();
            devis.setNomClient((nom == null || nom.trim().isEmpty())
                    ? VenteService.CLIENT_DE_PASSAGE : nom);
        }
    }

    private DevisResponse toResponse(Devis devis) {
        StatutDevis statut = DevisCalculator.statutEffectif(
                devis.getStatut(), devis.getDateExpiration(), LocalDate.now());

        List<LigneDevisDto> lignes = devis.getLignesDevis().stream()
                .map(l -> LigneDevisDto.builder()
                        .id(l.getId())
                        .produitId(l.getProduit().getId())
                        .produit(produitService.findById(l.getProduit().getId()).orElse(null))
                        .quantite(l.getQuantite())
                        .prixUnitaire(l.getPrixUnitaire())
                        .montantTotal(l.getMontantTotal())
                        .build())
                .collect(Collectors.toList());

        return DevisResponse.builder()
                .id(devis.getId())
                .reference("DEV-" + devis.getId())
                .dateDevis(devis.getDateDevis())
                .dateDevisFormatted(devis.getDateDevis() != null ? devis.getDateDevis().format(DATE_HEURE) : "")
                .dateExpiration(devis.getDateExpiration())
                .dateExpirationFormatted(devis.getDateExpiration() != null ? devis.getDateExpiration().format(DATE) : null)
                .nomClient(devis.getNomClient())
                .clientId(devis.getClient() != null ? devis.getClient().getId() : null)
                .clientTelephone(devis.getClient() != null ? devis.getClient().getTelephone() : null)
                .montantTotal(devis.getMontantTotal())
                .utilisateurNomComplet(devis.getUtilisateur() != null
                        ? devis.getUtilisateur().getNom() + " " + devis.getUtilisateur().getPrenom() : "")
                .statut(statut.name())
                .statutLibelle(statut.getLibelle())
                .numeroFacture(devis.getNumeroFacture())
                .venteId(devis.getVenteId())
                .lignesDevis(lignes != null ? lignes : new ArrayList<>())
                .build();
    }
}
