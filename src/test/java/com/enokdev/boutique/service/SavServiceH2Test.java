package com.enokdev.boutique.service;

import com.enokdev.boutique.config.PersistenceConfig;
import com.enokdev.boutique.dto.SavResultatDto;
import com.enokdev.boutique.model.LigneVente;
import com.enokdev.boutique.model.Produit;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.repository.LigneVenteRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vérifie, sur une vraie base H2, la recherche SAV par numéro de série
 * (issue #17 — F2) : la table de collection des numéros de série est bien créée
 * par l'auto-DDL, la requête de jointure retrouve la vente (facture, date,
 * client, produit) et l'état de la garantie est calculé par rapport à une date
 * de référence injectée (déterministe).
 */
class SavServiceH2Test {

    /** Bean utilitaire pour persister les entités de préparation dans la transaction. */
    @Repository
    static class TestPersist {
        @PersistenceContext
        EntityManager em;

        void persist(Object entity) {
            em.persist(entity);
        }
    }

    @Configuration
    @Import(PersistenceConfig.class)
    static class TestConfig {
        @Bean
        LigneVenteRepository ligneVenteRepository() {
            return new LigneVenteRepository();
        }

        @Bean
        SavService savService(LigneVenteRepository repo) {
            return new SavService(repo);
        }

        @Bean
        TestPersist testPersist() {
            return new TestPersist();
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
        String dbPath = tempDir.resolve("boutique-sav-test").toAbsolutePath().toString();
        System.setProperty("BOUTIQUE_DB_URL", "jdbc:h2:file:" + dbPath + ";DB_CLOSE_DELAY=-1");
        context = new AnnotationConfigApplicationContext(TestConfig.class);
    }

    private TransactionTemplate tx() {
        return new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
    }

    private Utilisateur utilisateur() {
        return Utilisateur.builder()
                .numeroMatricule("M-001")
                .nom("Dupont").prenom("Jean")
                .sexe(Utilisateur.Sexe.HOMME)
                .identifiant("jdupont")
                .motDePasse("x")
                .role(Utilisateur.Role.VENDEUR)
                .build();
    }

    private Produit produit(int dureeGarantieMois) {
        return Produit.builder()
                .nom("Réfrigérateur")
                .description("Combiné")
                .prixUnitaire(new BigDecimal("150000"))
                .quantiteStock(10)
                .dureeGarantieMois(dureeGarantieMois)
                .build();
    }

    /** Persiste une vente d'une ligne portant un numéro de série, et renvoie son id de vente. */
    private Long creerVente(LocalDateTime dateVente, Produit produit, String numeroSerie,
                            String numeroFacture, String nomClient) {
        TestPersist persist = context.getBean(TestPersist.class);
        return tx().execute(status -> {
            Utilisateur u = utilisateur();
            persist.persist(u);
            persist.persist(produit);

            Vente vente = new Vente();
            vente.setDateVente(dateVente);
            vente.setNomClient(nomClient);
            vente.setMontantTotal(produit.getPrixUnitaire());
            vente.setNumeroFacture(numeroFacture);
            vente.setUtilisateur(u);

            LigneVente ligne = new LigneVente();
            ligne.setVente(vente);
            ligne.setProduit(produit);
            ligne.setQuantite(1);
            ligne.setPrixUnitaire(produit.getPrixUnitaire());
            ligne.setMontantTotal(produit.getPrixUnitaire());
            ligne.setNumerosSerie(List.of(numeroSerie));
            vente.addLigneVente(ligne);

            persist.persist(vente);
            persist.persist(ligne);
            return vente.getId();
        });
    }

    @Test
    void recherche_trouveLaVente_etGarantieValide(@TempDir Path tempDir) {
        demarrer(tempDir);
        LocalDateTime maintenant = LocalDateTime.of(2026, 1, 1, 12, 0);
        // Vente il y a 1 mois, garantie 24 mois : encore sous garantie.
        Long venteId = creerVente(maintenant.minusMonths(1), produit(24), "SN-ABC-123",
                "FAC-2025-00007", "Awa Traoré");

        SavService sav = context.getBean(SavService.class);
        List<SavResultatDto> resultats = sav.rechercher("SN-ABC-123", maintenant);

        assertEquals(1, resultats.size());
        SavResultatDto r = resultats.get(0);
        assertEquals(venteId, r.getVenteId());
        assertEquals("FAC-2025-00007", r.getNumeroFacture());
        assertEquals("Awa Traoré", r.getNomClient());
        assertEquals("Réfrigérateur", r.getProduitNom());
        assertEquals(24, r.getDureeGarantieMois());
        assertTrue(r.isAGarantie());
        assertTrue(r.isSousGarantie(), "La garantie doit être valide 1 mois après la vente");
    }

    @Test
    void recherche_insensibleALaCasse_etGarantieExpiree(@TempDir Path tempDir) {
        demarrer(tempDir);
        LocalDateTime maintenant = LocalDateTime.of(2026, 1, 1, 12, 0);
        // Vente il y a 25 mois, garantie 24 mois : expirée.
        creerVente(maintenant.minusMonths(25), produit(24), "SN-XYZ-999",
                "FAC-2023-00001", "Boureima Sawadogo");

        SavService sav = context.getBean(SavService.class);
        // Recherche en minuscules avec espaces : doit quand même trouver.
        List<SavResultatDto> resultats = sav.rechercher("  sn-xyz-999  ", maintenant);

        assertEquals(1, resultats.size());
        SavResultatDto r = resultats.get(0);
        assertEquals("SN-XYZ-999", r.getNumeroSerie(), "La casse enregistrée doit être renvoyée");
        assertTrue(r.isAGarantie());
        assertFalse(r.isSousGarantie(), "La garantie doit être expirée 25 mois après la vente");
    }

    @Test
    void recherche_produitSansGarantie(@TempDir Path tempDir) {
        demarrer(tempDir);
        LocalDateTime maintenant = LocalDateTime.of(2026, 1, 1, 12, 0);
        creerVente(maintenant.minusDays(1), produit(0), "SN-NOGAR-1",
                "FAC-2026-00001", "Client");

        SavService sav = context.getBean(SavService.class);
        List<SavResultatDto> resultats = sav.rechercher("SN-NOGAR-1", maintenant);

        assertEquals(1, resultats.size());
        assertFalse(resultats.get(0).isAGarantie());
        assertFalse(resultats.get(0).isSousGarantie());
    }

    @Test
    void recherche_inconnu_renvoieVide(@TempDir Path tempDir) {
        demarrer(tempDir);
        LocalDateTime maintenant = LocalDateTime.of(2026, 1, 1, 12, 0);
        creerVente(maintenant.minusDays(1), produit(12), "SN-REAL",
                "FAC-2026-00002", "Client");

        SavService sav = context.getBean(SavService.class);
        assertTrue(sav.rechercher("SN-INEXISTANT", maintenant).isEmpty());
        assertTrue(sav.rechercher("   ", maintenant).isEmpty());
        assertTrue(sav.rechercher(null, maintenant).isEmpty());
    }
}
