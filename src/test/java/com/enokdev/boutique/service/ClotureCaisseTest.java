package com.enokdev.boutique.service;

import com.enokdev.boutique.dto.EncaissementMoyenDto;
import com.enokdev.boutique.model.MoyenPaiement;
import com.enokdev.boutique.model.Paiement;
import com.enokdev.boutique.model.Vente;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Logique pure de la clôture de caisse journalière — rapport Z (issue #21 — F12).
 * Totaux par moyen de paiement, nombre de factures, total des ventes, crédits
 * accordés et gestion des bornes de journée. Argent en BigDecimal ; montants
 * null traités comme zéro.
 */
class ClotureCaisseTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 11, 30);

    private static void assertMontant(String attendu, BigDecimal reel) {
        assertEquals(0, new BigDecimal(attendu).compareTo(reel),
                () -> "attendu " + attendu + " mais " + reel);
    }

    private static Paiement paiement(String montant, MoyenPaiement moyen, LocalDateTime date) {
        return Paiement.builder()
                .montant(montant == null ? null : new BigDecimal(montant))
                .moyenPaiement(moyen)
                .datePaiement(date)
                .build();
    }

    private static Vente vente(String total, String paye, LocalDateTime date) {
        return Vente.builder()
                .montantTotal(total == null ? null : new BigDecimal(total))
                .montantPaye(paye == null ? null : new BigDecimal(paye))
                .dateVente(date)
                .build();
    }

    private static BigDecimal montantDe(ClotureCaisse.RapportZ r, MoyenPaiement moyen) {
        return r.encaissementsParMoyen().stream()
                .filter(l -> l.getMoyen().equals(moyen.name()))
                .map(EncaissementMoyenDto::getMontant)
                .findFirst()
                .orElseThrow();
    }

    // --------------------------------------------- totaux par moyen de paiement

    @Test
    void encaissements_contient_tous_les_moyens_dans_l_ordre_de_l_enum_meme_a_zero() {
        ClotureCaisse.RapportZ r = ClotureCaisse.rapportDuJour(JOUR, List.of(), List.of());

        List<EncaissementMoyenDto> lignes = r.encaissementsParMoyen();
        assertEquals(MoyenPaiement.values().length, lignes.size(),
                "une ligne par moyen de paiement");
        for (int i = 0; i < MoyenPaiement.values().length; i++) {
            assertEquals(MoyenPaiement.values()[i].name(), lignes.get(i).getMoyen(),
                    "ordre de l'énum préservé");
            assertMontant("0", lignes.get(i).getMontant());
        }
        assertMontant("0", r.totalEncaisse());
    }

    @Test
    void encaissements_groupes_par_moyen_sont_exacts() {
        List<Paiement> paiements = List.of(
                paiement("1000", MoyenPaiement.ESPECES, JOUR.atTime(9, 0)),
                paiement("500", MoyenPaiement.ESPECES, JOUR.atTime(10, 0)),
                paiement("2000", MoyenPaiement.ORANGE_MONEY, JOUR.atTime(11, 0)),
                paiement("750", MoyenPaiement.WAVE, JOUR.atTime(12, 0)),
                paiement("300", MoyenPaiement.SANK, JOUR.atTime(13, 0)));

        ClotureCaisse.RapportZ r = ClotureCaisse.rapportDuJour(JOUR, paiements, List.of());

        assertMontant("1500", montantDe(r, MoyenPaiement.ESPECES));
        assertMontant("2000", montantDe(r, MoyenPaiement.ORANGE_MONEY));
        assertMontant("0", montantDe(r, MoyenPaiement.MOOV_MONEY));
        assertMontant("750", montantDe(r, MoyenPaiement.WAVE));
        assertMontant("300", montantDe(r, MoyenPaiement.SANK));
        assertMontant("4550", r.totalEncaisse());
    }

    @Test
    void montant_null_traite_comme_zero_et_moyen_null_compte_en_especes() {
        List<Paiement> paiements = List.of(
                paiement(null, MoyenPaiement.ESPECES, JOUR.atTime(9, 0)),
                paiement("400", null, JOUR.atTime(10, 0)));

        ClotureCaisse.RapportZ r = ClotureCaisse.rapportDuJour(JOUR, paiements, List.of());

        assertMontant("400", montantDe(r, MoyenPaiement.ESPECES));
        assertMontant("400", r.totalEncaisse());
    }

    // ------------------------------------------------------- bornes de journée

    @Test
    void bornes_de_journee_incluent_23h59_et_excluent_les_autres_jours() {
        List<Paiement> paiements = List.of(
                paiement("100", MoyenPaiement.ESPECES, JOUR.atTime(LocalTime.MAX)),       // inclus
                paiement("100", MoyenPaiement.ESPECES, JOUR.atStartOfDay()),              // inclus
                paiement("999", MoyenPaiement.ESPECES, JOUR.plusDays(1).atStartOfDay()),  // exclu (lendemain)
                paiement("999", MoyenPaiement.ESPECES, JOUR.minusDays(1).atTime(23, 59)));// exclu (veille)

        ClotureCaisse.RapportZ r = ClotureCaisse.rapportDuJour(JOUR, paiements, List.of());

        assertMontant("200", r.totalEncaisse());
        assertMontant("200", montantDe(r, MoyenPaiement.ESPECES));
    }

    // -------------------------------- nombre de factures / total ventes / crédits

    @Test
    void factures_total_ventes_et_credits_du_jour_sont_exacts() {
        List<Vente> ventes = List.of(
                vente("1000", "1000", JOUR.atTime(9, 0)),   // payée : crédit 0
                vente("2000", "500", JOUR.atTime(10, 0)),   // partielle : crédit 1500
                vente("3000", "0", JOUR.atTime(11, 0)),     // crédit : 3000
                vente("5000", "5000", JOUR.plusDays(1).atTime(9, 0))); // autre jour : ignorée

        ClotureCaisse.RapportZ r = ClotureCaisse.rapportDuJour(JOUR, List.of(), ventes);

        assertEquals(3L, r.nombreFactures());
        assertMontant("6000", r.totalVentes());      // 1000 + 2000 + 3000
        assertMontant("4500", r.creditsAccordes());  // 0 + 1500 + 3000
    }

    @Test
    void credits_ignorent_le_surpaiement_jamais_negatif() {
        List<Vente> ventes = List.of(
                vente("1000", "1200", JOUR.atTime(9, 0)), // sur-payée : crédit borné à 0
                vente("2000", "500", JOUR.atTime(10, 0)));

        ClotureCaisse.RapportZ r = ClotureCaisse.rapportDuJour(JOUR, List.of(), ventes);

        assertEquals(2L, r.nombreFactures());
        assertMontant("1500", r.creditsAccordes());
    }

    // ------------------------------------------------------------ robustesse

    @Test
    void listes_null_donnent_un_rapport_vide_mais_complet() {
        ClotureCaisse.RapportZ r = ClotureCaisse.rapportDuJour(JOUR, null, null);

        assertEquals(0L, r.nombreFactures());
        assertMontant("0", r.totalEncaisse());
        assertMontant("0", r.totalVentes());
        assertMontant("0", r.creditsAccordes());
        assertEquals(MoyenPaiement.values().length, r.encaissementsParMoyen().size());
    }

    @Test
    void scenario_complet_encaissements_et_ventes_independants() {
        // Encaissement d'un versement sur une vente à crédit d'un jour précédent :
        // compte dans l'encaissé du jour mais pas dans les ventes/crédits du jour.
        List<Paiement> paiements = List.of(
                paiement("1000", MoyenPaiement.ESPECES, JOUR.atTime(9, 0)),     // règlement vente du jour
                paiement("2000", MoyenPaiement.ORANGE_MONEY, JOUR.atTime(15, 0))); // versement sur ancien crédit
        List<Vente> ventes = List.of(
                vente("1000", "1000", JOUR.atTime(9, 0))); // vente comptant du jour

        ClotureCaisse.RapportZ r = ClotureCaisse.rapportDuJour(JOUR, paiements, ventes);

        assertMontant("3000", r.totalEncaisse());
        assertEquals(1L, r.nombreFactures());
        assertMontant("1000", r.totalVentes());
        assertMontant("0", r.creditsAccordes());
    }
}
