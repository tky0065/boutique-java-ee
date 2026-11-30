package com.enokdev.boutique.service;

import com.enokdev.boutique.config.PersistenceConfig;
import com.enokdev.boutique.model.MoyenPaiement;
import com.enokdev.boutique.model.Paiement;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.repository.PaiementRepository;
import com.enokdev.boutique.repository.UtilisateurRepository;
import com.enokdev.boutique.repository.VenteRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vérifie, sur une vraie base H2, la clôture de caisse journalière — rapport Z
 * (issue #21 — F12) : la requête {@code PaiementRepository.findByDatePaiementBetween}
 * et le chemin service {@code ClotureCaisseService.rapportDuJour} (encaissé par
 * moyen, nombre de factures, total des ventes, crédits accordés, bornes de
 * journée). Une incohérence JPQL échouerait ici, pas à la compilation.
 */
class ClotureCaisseH2Test {

    @Configuration
    @Import(PersistenceConfig.class)
    static class TestConfig {
        @Bean UtilisateurRepository utilisateurRepository() { return new UtilisateurRepository(); }
        @Bean VenteRepository venteRepository() { return new VenteRepository(); }
        @Bean PaiementRepository paiementRepository() { return new PaiementRepository(); }
        @Bean ClotureCaisseService clotureCaisseService(PaiementRepository p, VenteRepository v) {
            return new ClotureCaisseService(p, v);
        }
    }

    private AnnotationConfigApplicationContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
        System.clearProperty("BOUTIQUE_DB_URL");
    }

    private void demarrer(Path tempDir) {
        String dbPath = tempDir.resolve("boutique-cloture-test").toAbsolutePath().toString();
        System.setProperty("BOUTIQUE_DB_URL", "jdbc:h2:file:" + dbPath + ";DB_CLOSE_DELAY=-1");
        context = new AnnotationConfigApplicationContext(TestConfig.class);
    }

    private <T> T enTransaction(java.util.function.Supplier<T> action) {
        TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        return tx.execute(status -> action.get());
    }

    private Utilisateur vendeur(String matricule) {
        return Utilisateur.builder()
                .numeroMatricule(matricule)
                .nom("Vendeur").prenom("Test")
                .sexe(Utilisateur.Sexe.HOMME)
                .identifiant("id-" + matricule)
                .motDePasse("x")
                .role(Utilisateur.Role.VENDEUR)
                .build();
    }

    private Vente vente(Utilisateur u, String total, String paye, LocalDateTime date) {
        BigDecimal t = new BigDecimal(total);
        BigDecimal p = new BigDecimal(paye);
        return Vente.builder()
                .dateVente(date)
                .nomClient("Client de passage")
                .montantTotal(t)
                .montantPaye(p)
                .statut(PaiementCalculator.statut(t, p))
                .utilisateur(u)
                .build();
    }

    private Paiement paiement(Vente v, String montant, MoyenPaiement moyen, LocalDateTime date) {
        return Paiement.builder()
                .vente(v)
                .montant(new BigDecimal(montant))
                .moyenPaiement(moyen)
                .datePaiement(date)
                .build();
    }

    @Test
    void cloture_du_jour_agrege_encaissements_factures_ventes_et_credits(@TempDir Path tempDir) {
        demarrer(tempDir);

        LocalDate jour = LocalDate.of(2026, 11, 30);
        LocalDateTime hier = jour.minusDays(1).atTime(16, 0);
        LocalDateTime demain = jour.plusDays(1).atStartOfDay();

        enTransaction(() -> {
            UtilisateurRepository users = context.getBean(UtilisateurRepository.class);
            VenteRepository ventes = context.getBean(VenteRepository.class);
            PaiementRepository paiements = context.getBean(PaiementRepository.class);

            Utilisateur u = users.save(vendeur("M001"));

            // Vente comptant du jour : 1000 espèces (règlement initial).
            Vente v1 = ventes.save(vente(u, "1000", "1000", jour.atTime(9, 0)));
            paiements.save(paiement(v1, "1000", MoyenPaiement.ESPECES, jour.atTime(9, 0)));

            // Vente partielle du jour : total 5000, payé 2000 par Orange Money
            // (crédit accordé = 3000).
            Vente v2 = ventes.save(vente(u, "5000", "2000", jour.atTime(11, 0)));
            paiements.save(paiement(v2, "2000", MoyenPaiement.ORANGE_MONEY, jour.atTime(11, 0)));

            // Vente à crédit total du jour : 3000, rien payé (crédit = 3000).
            ventes.save(vente(u, "3000", "0", jour.atTime(14, 0)));

            // Versement du jour sur la vente partielle de la veille (ancien
            // crédit) : 1500 Wave. Compte dans l'encaissé du jour mais pas dans
            // les ventes/crédits du jour.
            Vente vHier = ventes.save(vente(u, "4000", "0", hier));
            paiements.save(paiement(vHier, "1500", MoyenPaiement.WAVE, jour.atTime(17, 0)));

            // Paiement du lendemain (hors bornes) : ne doit pas compter.
            Vente vDemain = ventes.save(vente(u, "9999", "9999", demain));
            paiements.save(paiement(vDemain, "9999", MoyenPaiement.ESPECES, demain));

            return null;
        });

        ClotureCaisse.RapportZ r = enTransaction(() ->
                context.getBean(ClotureCaisseService.class).rapportDuJour(jour));

        // Encaissé du jour par moyen : ESPECES 1000, ORANGE 2000, WAVE 1500 ; total 4500.
        assertEquals(0, new BigDecimal("4500").compareTo(r.totalEncaisse()), "total encaissé");
        assertEquals(0, new BigDecimal("1000").compareTo(montant(r, MoyenPaiement.ESPECES)));
        assertEquals(0, new BigDecimal("2000").compareTo(montant(r, MoyenPaiement.ORANGE_MONEY)));
        assertEquals(0, new BigDecimal("1500").compareTo(montant(r, MoyenPaiement.WAVE)));
        assertEquals(0, BigDecimal.ZERO.compareTo(montant(r, MoyenPaiement.MOOV_MONEY)));
        assertEquals(0, BigDecimal.ZERO.compareTo(montant(r, MoyenPaiement.SANK)));

        // Ventes du jour : 3 factures (v1, v2, crédit total ; pas hier ni demain).
        assertEquals(3L, r.nombreFactures(), "nombre de factures du jour");
        // Total des ventes du jour = 1000 + 5000 + 3000 = 9000.
        assertEquals(0, new BigDecimal("9000").compareTo(r.totalVentes()), "total des ventes");
        // Crédits accordés du jour = 0 + 3000 + 3000 = 6000.
        assertEquals(0, new BigDecimal("6000").compareTo(r.creditsAccordes()), "crédits accordés");

        // Journée sans activité : rapport vide mais complet (tous les moyens présents).
        ClotureCaisse.RapportZ vide = enTransaction(() ->
                context.getBean(ClotureCaisseService.class).rapportDuJour(jour.plusDays(5)));
        assertEquals(0L, vide.nombreFactures());
        assertEquals(0, BigDecimal.ZERO.compareTo(vide.totalEncaisse()));
        assertEquals(MoyenPaiement.values().length, vide.encaissementsParMoyen().size());
    }

    private BigDecimal montant(ClotureCaisse.RapportZ r, MoyenPaiement moyen) {
        return r.encaissementsParMoyen().stream()
                .filter(l -> l.getMoyen().equals(moyen.name()))
                .map(com.enokdev.boutique.dto.EncaissementMoyenDto::getMontant)
                .findFirst()
                .orElseThrow();
    }
}
