package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.CreanceClientDto;
import com.enokdev.boutique.model.MoyenPaiement;
import com.enokdev.boutique.model.Paiement;
import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.repository.PaiementRepository;
import com.enokdev.boutique.repository.VenteRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Encaissement des versements et consultation des créances (issue #15 — F8).
 *
 * <p>L'arithmétique (reste dû, statut) est déléguée à {@link PaiementCalculator} ;
 * ce service orchestre la persistance et maintient l'invariant
 * {@code vente.montantPaye == somme des paiements}.</p>
 */
@Service
@Transactional
@RequiredArgsConstructor
public class PaiementService {

    private final PaiementRepository paiementRepository;
    private final VenteRepository venteRepository;
    private final Logger log = LogManager.getLogger();

    /**
     * Encaisse un versement sur une vente et recalcule son statut.
     *
     * @throws EntityNotFoundException  si la vente est introuvable
     * @throws IllegalArgumentException si le montant est nul/négatif ou dépasse le reste dû
     */
    public void enregistrerVersement(Long venteId, BigDecimal montant,
                                     MoyenPaiement moyen, String reference) {
        Vente vente = venteRepository.findById(venteId)
                .orElseThrow(() -> new EntityNotFoundException("Vente non trouvée: " + venteId));

        if (montant == null || montant.signum() <= 0) {
            throw new IllegalArgumentException("Le montant du versement doit être positif.");
        }
        BigDecimal dejaPaye = vente.getMontantPaye() != null ? vente.getMontantPaye() : BigDecimal.ZERO;
        BigDecimal resteDu = PaiementCalculator.resteDu(vente.getMontantTotal(), dejaPaye);
        if (montant.compareTo(resteDu) > 0) {
            throw new IllegalArgumentException(
                    "Le versement dépasse le reste dû (" + resteDu + " FCFA).");
        }

        paiementRepository.save(Paiement.builder()
                .vente(vente)
                .montant(montant)
                .datePaiement(LocalDateTime.now())
                .moyenPaiement(moyen != null ? moyen : MoyenPaiement.ESPECES)
                .reference(reference == null || reference.isBlank() ? null : reference.trim())
                .build());

        BigDecimal nouveauPaye = dejaPaye.add(montant);
        vente.setMontantPaye(nouveauPaye);
        vente.setStatut(PaiementCalculator.statut(vente.getMontantTotal(), nouveauPaye));
        venteRepository.save(vente);
        log.info("Versement de {} enregistré sur la vente {} (nouveau statut: {})",
                montant, venteId, vente.getStatut());
    }

    // ------------------------------------------------------------- Créances

    @Transactional(readOnly = true)
    public BigDecimal totalCreanceParClient(Long clientId) {
        BigDecimal total = venteRepository.totalCreanceParClient(clientId);
        return total != null ? total : BigDecimal.ZERO;
    }

    /** Ventes non soldées d'un client (reste dû > 0), plus récentes d'abord. */
    @Transactional(readOnly = true)
    public List<Vente> ventesNonSoldeesParClient(Long clientId) {
        return venteRepository.findByClientId(clientId).stream()
                .filter(v -> PaiementCalculator.resteDuVente(v).signum() > 0)
                .toList();
    }

    /** Vue d'ensemble : clients débiteurs et leur créance totale (base de F9). */
    @Transactional(readOnly = true)
    public List<CreanceClientDto> creancesParClient() {
        return creancesParClient(null, null);
    }

    /**
     * Vue des créances outillée pour les relances (issue #20 — F9) : calcule
     * l'ancienneté (âge de la créance la plus ancienne), filtre sur nom /
     * téléphone puis trie (montant décroissant par défaut, ou ancienneté).
     *
     * @param tri     {@code "anciennete"} ou {@code "montant"} (défaut)
     * @param filtre  texte de recherche sur nom / téléphone (optionnel)
     */
    @Transactional(readOnly = true)
    public List<CreanceClientDto> creancesParClient(String tri, String filtre) {
        LocalDate aujourdhui = LocalDate.now();
        List<CreanceClientDto> creances = venteRepository.creancesGroupeesParClient();
        creances.forEach(c -> {
            c.setAncienneteJours(
                    RelanceCreances.ancienneteJours(c.getDateVentePlusAncienne(), aujourdhui));
            c.setLienWhatsApp(RelanceCreances.lienWhatsApp(
                    c.getClientTelephone(), RelanceCreances.messageRelance(c)));
        });
        List<CreanceClientDto> filtrees = RelanceCreances.filtrer(creances, filtre);
        return RelanceCreances.trier(filtrees, tri);
    }

    /** Backfill des ventes antérieures à F8 (statut non renseigné -> Payée). */
    public int initialiserVentesHeritees() {
        return venteRepository.initialiserVentesHeritees();
    }
}
