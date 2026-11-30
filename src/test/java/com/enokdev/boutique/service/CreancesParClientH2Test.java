package com.enokdev.boutique.service;

import com.enokdev.boutique.config.PersistenceConfig;
import com.enokdev.boutique.dto.CreanceClientDto;
import com.enokdev.boutique.model.Client;
import com.enokdev.boutique.model.StatutVente;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.model.Vente;
import com.enokdev.boutique.repository.ClientRepository;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vérifie, sur une vraie base H2, la requête d'agrégation des créances par
 * client (issue #15 étendue par #20) : liaison du {@code SELECT new
 * CreanceClientDto(...)} à 6 arguments avec {@code MIN(v.dateVente)}, puis le
 * chemin service {@code creancesParClient(tri, filtre)} (ancienneté, tri,
 * filtre). Une incohérence constructeur/JPQL échouerait ici, pas à la
 * compilation.
 */
class CreancesParClientH2Test {

    @Configuration
    @Import(PersistenceConfig.class)
    static class TestConfig {
        @Bean ClientRepository clientRepository() { return new ClientRepository(); }
        @Bean UtilisateurRepository utilisateurRepository() { return new UtilisateurRepository(); }
        @Bean VenteRepository venteRepository() { return new VenteRepository(); }
        @Bean PaiementRepository paiementRepository() { return new PaiementRepository(); }
        @Bean PaiementService paiementService(PaiementRepository p, VenteRepository v) {
            return new PaiementService(p, v);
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
        String dbPath = tempDir.resolve("boutique-creances-test").toAbsolutePath().toString();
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

    private Vente vente(Client client, Utilisateur u, String total, String paye, LocalDateTime date) {
        BigDecimal t = new BigDecimal(total);
        BigDecimal p = new BigDecimal(paye);
        return Vente.builder()
                .dateVente(date)
                .nomClient(client.getNom())
                .client(client)
                .montantTotal(t)
                .montantPaye(p)
                .statut(PaiementCalculator.statut(t, p))
                .utilisateur(u)
                .build();
    }

    @Test
    void agrege_reste_du_min_date_et_trie(@TempDir Path tempDir) {
        demarrer(tempDir);

        LocalDate aujourdhui = LocalDate.now();
        LocalDateTime vieux = aujourdhui.minusDays(40).atStartOfDay();
        LocalDateTime recent = aujourdhui.minusDays(3).atStartOfDay();

        enTransaction(() -> {
            ClientRepository clients = context.getBean(ClientRepository.class);
            UtilisateurRepository users = context.getBean(UtilisateurRepository.class);
            VenteRepository ventes = context.getBean(VenteRepository.class);

            Utilisateur u = users.save(vendeur("M001"));

            // Awa : deux ventes à crédit (reste 600 + 2000 = 2600), la plus
            // ancienne il y a 40 j.
            Client awa = clients.save(Client.builder().nom("Awa Diop").telephone("770000001").build());
            ventes.save(vente(awa, u, "1000", "400", vieux));
            ventes.save(vente(awa, u, "2000", "0", recent));

            // Moussa : une vente à crédit (reste 500), il y a 3 j.
            Client moussa = clients.save(Client.builder().nom("Moussa Fall").telephone("781234567").build());
            ventes.save(vente(moussa, u, "500", "0", recent));

            // Fatou : entièrement payée -> absente des créances.
            Client fatou = clients.save(Client.builder().nom("Fatou Sow").telephone("769999999").build());
            ventes.save(vente(fatou, u, "3000", "3000", vieux));
            return null;
        });

        // Tri par montant (défaut) : Awa (2600) avant Moussa (500) ; Fatou absente.
        List<CreanceClientDto> parMontant = enTransaction(() ->
                context.getBean(PaiementService.class).creancesParClient(null, null));
        assertEquals(2, parMontant.size(), "Seuls les clients à reste dû doivent apparaître");
        assertEquals("Awa Diop", parMontant.get(0).getClientNom());
        assertEquals(0, new BigDecimal("2600").compareTo(parMontant.get(0).getTotalCreance()));
        assertEquals(2L, parMontant.get(0).getNombreVentes());
        // MIN(dateVente) = la vente la plus ancienne (40 j) -> ancienneté ~40.
        assertEquals(40, parMontant.get(0).getAncienneteJours());
        assertNotNull(parMontant.get(0).getLienWhatsApp());
        assertTrue(parMontant.get(0).getLienWhatsApp().startsWith("https://wa.me/770000001"));

        // Tri par ancienneté : Awa (40 j) avant Moussa (3 j).
        List<CreanceClientDto> parAnciennete = enTransaction(() ->
                context.getBean(PaiementService.class)
                        .creancesParClient(RelanceCreances.TRI_ANCIENNETE, null));
        assertEquals("Awa Diop", parAnciennete.get(0).getClientNom());
        assertEquals("Moussa Fall", parAnciennete.get(1).getClientNom());

        // Filtre par nom.
        List<CreanceClientDto> filtre = enTransaction(() ->
                context.getBean(PaiementService.class).creancesParClient(null, "moussa"));
        assertEquals(1, filtre.size());
        assertEquals("Moussa Fall", filtre.get(0).getClientNom());
    }
}
