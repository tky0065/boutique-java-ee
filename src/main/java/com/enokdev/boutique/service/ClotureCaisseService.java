package com.enokdev.boutique.service;

import com.enokdev.boutique.model.Paiement;
import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.repository.PaiementRepository;
import com.enokdev.boutique.repository.VenteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Clôture de caisse journalière — rapport Z (issue #21 — F12).
 *
 * <p>Lecture seule : récupère les versements et les ventes de la journée puis
 * délègue l'agrégation à {@link ClotureCaisse} (logique pure, testable). Suit
 * le motif des autres services d'agrégation ({@code PaiementService}).</p>
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ClotureCaisseService {

    private final PaiementRepository paiementRepository;
    private final VenteRepository venteRepository;

    /**
     * Rapport Z d'une journée. {@code jour} {@code null} → aujourd'hui. La borne
     * de fin est 23:59:59.999999999 (bornes incluses côté base) ; l'agrégation
     * refiltre par date pour garantir des bornes exactes.
     */
    public ClotureCaisse.RapportZ rapportDuJour(LocalDate jour) {
        LocalDate j = jour != null ? jour : LocalDate.now();
        LocalDateTime debut = j.atStartOfDay();
        LocalDateTime fin = j.atTime(LocalTime.MAX);

        List<Paiement> paiements = paiementRepository.findByDatePaiementBetween(debut, fin);
        List<Vente> ventes = venteRepository.findByDateVenteBetween(debut, fin);

        return ClotureCaisse.rapportDuJour(j, paiements, ventes);
    }
}
