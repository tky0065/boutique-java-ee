package com.enokdev.boutique.service;

import com.enokdev.boutique.model.StatutVente;
import com.enokdev.boutique.model.Vente;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Logique pure des paiements / créances (issue #15 — F8).
 * Argent en BigDecimal, XOF sans décimale ; paiements null traités comme zéro.
 */
class PaiementCalculatorTest {

    private static void assertMontant(String attendu, BigDecimal reel) {
        assertEquals(0, new BigDecimal(attendu).compareTo(reel),
                () -> "attendu " + attendu + " mais " + reel);
    }

    // -------------------------------------------------------------- resteDu

    @Test
    void resteDu_normal_estTotalMoinsPaye() {
        assertMontant("600", PaiementCalculator.resteDu(new BigDecimal("1000"), new BigDecimal("400")));
    }

    @Test
    void resteDu_surpaye_estZero() {
        assertMontant("0", PaiementCalculator.resteDu(new BigDecimal("1000"), new BigDecimal("1200")));
    }

    @Test
    void resteDu_payeNull_estTotal() {
        assertMontant("1000", PaiementCalculator.resteDu(new BigDecimal("1000"), null));
    }

    @Test
    void resteDu_totalNull_estZero() {
        assertMontant("0", PaiementCalculator.resteDu(null, new BigDecimal("400")));
    }

    // --------------------------------------------------------------- statut

    @Test
    void statut_payeZero_estCredit() {
        assertEquals(StatutVente.CREDIT,
                PaiementCalculator.statut(new BigDecimal("1000"), BigDecimal.ZERO));
    }

    @Test
    void statut_payeNull_estCredit() {
        assertEquals(StatutVente.CREDIT,
                PaiementCalculator.statut(new BigDecimal("1000"), null));
    }

    @Test
    void statut_partiel_estPartielle() {
        assertEquals(StatutVente.PARTIELLE,
                PaiementCalculator.statut(new BigDecimal("1000"), new BigDecimal("400")));
    }

    @Test
    void statut_complet_estPayee() {
        assertEquals(StatutVente.PAYEE,
                PaiementCalculator.statut(new BigDecimal("1000"), new BigDecimal("1000")));
    }

    @Test
    void statut_surpaye_estPayee() {
        assertEquals(StatutVente.PAYEE,
                PaiementCalculator.statut(new BigDecimal("1000"), new BigDecimal("1200")));
    }

    @Test
    void statut_total0_estPayee() {
        assertEquals(StatutVente.PAYEE,
                PaiementCalculator.statut(BigDecimal.ZERO, BigDecimal.ZERO));
    }

    // -------------------------------------------------------------- creance

    private Vente vente(String total, String paye) {
        Vente v = new Vente();
        v.setMontantTotal(new BigDecimal(total));
        v.setMontantPaye(paye == null ? null : new BigDecimal(paye));
        return v;
    }

    @Test
    void creance_sommeDesRestesDus() {
        // Payée (0) + Partielle (600) + Crédit (2000) = 2600
        List<Vente> ventes = List.of(
                vente("1000", "1000"),
                vente("1000", "400"),
                vente("2000", "0"));
        assertMontant("2600", PaiementCalculator.creance(ventes));
    }

    @Test
    void creance_ignoreSurpayes() {
        List<Vente> ventes = List.of(
                vente("1000", "1200"),
                vente("1000", "250"));
        assertMontant("750", PaiementCalculator.creance(ventes));
    }

    @Test
    void creance_listeVide_estZero() {
        assertMontant("0", PaiementCalculator.creance(List.of()));
    }

    @Test
    void creance_null_estZero() {
        assertMontant("0", PaiementCalculator.creance(null));
    }
}
