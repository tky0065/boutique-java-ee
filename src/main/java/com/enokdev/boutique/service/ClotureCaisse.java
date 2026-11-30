package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.EncaissementMoyenDto;
import com.enokdev.boutique.model.MoyenPaiement;
import com.enokdev.boutique.model.Paiement;
import com.enokdev.boutique.model.Vente;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Logique pure de la clôture de caisse journalière — rapport Z (issue #21 — F12).
 *
 * <p>Méthodes sans accès base (comme {@link PaiementCalculator} et
 * {@link RelanceCreances}) afin d'être testables unitairement et déterministes.
 * Argent en {@link BigDecimal}, XOF sans décimale ; montant {@code null} traité
 * comme zéro.</p>
 *
 * <p>Sémantique d'une journée {@code D} :</p>
 * <ul>
 *   <li><b>Encaissé du jour par moyen</b> = somme des {@link Paiement#getMontant()}
 *       dont la {@link Paiement#getDatePaiement()} tombe le jour {@code D},
 *       regroupés par {@link MoyenPaiement}. Source faisant foi : chaque
 *       versement (règlement initial à la caisse comme versement partiel
 *       ultérieur) crée un {@link Paiement}. Le total reflète donc l'argent
 *       réellement entré dans la journée, indépendamment de la date de vente.</li>
 *   <li><b>Nombre de factures</b> = nombre de {@link Vente} dont la
 *       {@link Vente#getDateVente()} tombe le jour {@code D}.</li>
 *   <li><b>Total des ventes</b> = somme des {@link Vente#getMontantTotal()} du jour.</li>
 *   <li><b>Crédits accordés du jour</b> = somme des restes dus <em>actuels</em>
 *       ({@code montantTotal − montantPaye}, borné à zéro) des ventes du jour :
 *       la part laissée à crédit sur les ventes effectuées ce jour. Calculé sur
 *       le {@code montantPaye} courant de la vente — c'est la clôture du soir
 *       même qui fait foi. Rééditer le rapport d'une journée passée reflète les
 *       règlements survenus depuis (le reste dû a baissé), ce qui est voulu pour
 *       un suivi « reste à encaisser », mais n'est donc pas figé à la date.</li>
 * </ul>
 *
 * <p>Le bornage de la journée est appliqué ici par égalité de date
 * ({@code dateTime.toLocalDate() == D}) : un versement à 23:59:59 est inclus,
 * un versement à 00:00:00 du lendemain exclu — ce qui rend la gestion des
 * bornes testable sans base de données.</p>
 */
public final class ClotureCaisse {

    private ClotureCaisse() {
    }

    private static BigDecimal nz(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /**
     * Résultat agrégé de la clôture d'une journée. {@code encaissementsParMoyen}
     * contient une ligne par {@link MoyenPaiement}, dans l'ordre de l'énum, y
     * compris les moyens à zéro.
     */
    public record RapportZ(
            LocalDate date,
            List<EncaissementMoyenDto> encaissementsParMoyen,
            BigDecimal totalEncaisse,
            long nombreFactures,
            BigDecimal totalVentes,
            BigDecimal creditsAccordes) {
    }

    /**
     * Calcule le rapport Z du jour {@code jour} à partir de l'ensemble des
     * paiements et ventes fournis. Les listes sont filtrées ici par date
     * (jour {@code D}) ; passer des listes plus larges reste donc correct.
     * Listes {@code null} traitées comme vides. {@code jour} {@code null} →
     * rapport vide (tous les totaux à zéro).
     */
    public static RapportZ rapportDuJour(LocalDate jour, List<Paiement> paiements, List<Vente> ventes) {
        // Totaux par moyen : tous les moyens initialisés à zéro, dans l'ordre de l'énum.
        Map<MoyenPaiement, BigDecimal> totaux = new EnumMap<>(MoyenPaiement.class);
        for (MoyenPaiement m : MoyenPaiement.values()) {
            totaux.put(m, BigDecimal.ZERO);
        }

        BigDecimal totalEncaisse = BigDecimal.ZERO;
        if (jour != null && paiements != null) {
            for (Paiement p : paiements) {
                if (p == null || p.getDatePaiement() == null) {
                    continue;
                }
                if (!jour.equals(p.getDatePaiement().toLocalDate())) {
                    continue;
                }
                MoyenPaiement moyen = p.getMoyenPaiement() != null
                        ? p.getMoyenPaiement() : MoyenPaiement.ESPECES;
                BigDecimal montant = nz(p.getMontant());
                totaux.merge(moyen, montant, BigDecimal::add);
                totalEncaisse = totalEncaisse.add(montant);
            }
        }

        List<EncaissementMoyenDto> lignes = new ArrayList<>();
        for (MoyenPaiement m : MoyenPaiement.values()) {
            lignes.add(EncaissementMoyenDto.builder()
                    .moyen(m.name())
                    .libelle(m.getLibelle())
                    .montant(totaux.get(m))
                    .build());
        }

        long nombreFactures = 0;
        BigDecimal totalVentes = BigDecimal.ZERO;
        BigDecimal creditsAccordes = BigDecimal.ZERO;
        if (jour != null && ventes != null) {
            for (Vente v : ventes) {
                if (v == null || v.getDateVente() == null) {
                    continue;
                }
                if (!jour.equals(v.getDateVente().toLocalDate())) {
                    continue;
                }
                nombreFactures++;
                totalVentes = totalVentes.add(nz(v.getMontantTotal()));
                creditsAccordes = creditsAccordes.add(PaiementCalculator.resteDuVente(v));
            }
        }

        return new RapportZ(jour, lignes, totalEncaisse, nombreFactures, totalVentes, creditsAccordes);
    }
}
