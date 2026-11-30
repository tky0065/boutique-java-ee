package com.enokdev.boutique.service;

import com.enokdev.boutique.config.PersistenceConfig;
import com.enokdev.boutique.repository.CompteurFactureRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vérifie, sur une vraie base H2, que l'attribution des numéros de facture
 * (issue #6 — F4) est séquentielle, sans trou, sans doublon, et remise à zéro
 * au changement d'année — en pilotant l'« année » en entrée plutôt qu'en
 * attendant un vrai changement de calendrier. Exerce le chemin complet
 * dépôt (verrou pessimiste) + service + transaction.
 */
class NumeroFactureServiceH2Test {

    @Configuration
    @Import(PersistenceConfig.class)
    static class TestConfig {
        @Bean
        CompteurFactureRepository compteurFactureRepository() {
            return new CompteurFactureRepository();
        }

        @Bean
        NumeroFactureService numeroFactureService(CompteurFactureRepository repo) {
            return new NumeroFactureService(repo);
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

    private NumeroFactureService demarrer(Path tempDir) {
        String dbPath = tempDir.resolve("boutique-fac-test").toAbsolutePath().toString();
        System.setProperty("BOUTIQUE_DB_URL", "jdbc:h2:file:" + dbPath + ";DB_CLOSE_DELAY=-1");
        context = new AnnotationConfigApplicationContext(TestConfig.class);
        return context.getBean(NumeroFactureService.class);
    }

    /** Attribue un numéro dans sa propre transaction (comme une validation de vente). */
    private String attribuerDansTransaction(NumeroFactureService service, int annee) {
        TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        return tx.execute(status -> service.attribuerProchainNumero(annee));
    }

    @Test
    void attribue_une_sequence_continue_sans_trou_ni_doublon(@TempDir Path tempDir) {
        NumeroFactureService service = demarrer(tempDir);

        Set<String> numeros = new HashSet<>();
        for (int i = 1; i <= 20; i++) {
            String numero = attribuerDansTransaction(service, 2026);
            assertEquals(String.format("FAC-2026-%05d", i), numero,
                    "La séquence doit être continue et sans trou");
            assertTrue(numeros.add(numero), "Aucun doublon ne doit être attribué");
        }
        assertEquals(20, numeros.size());
    }

    @Test
    void une_validation_annulee_ne_consomme_pas_de_numero(@TempDir Path tempDir) {
        NumeroFactureService service = demarrer(tempDir);
        TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));

        assertEquals("FAC-2026-00001", attribuerDansTransaction(service, 2026));

        // Validation qui échoue après l'attribution : la transaction est annulée,
        // donc l'incrément du compteur est annulé avec elle (aucun numéro consommé).
        assertThrows(RuntimeException.class, () -> tx.execute(status -> {
            service.attribuerProchainNumero(2026); // aurait été 00002
            throw new RuntimeException("échec simulé de la validation");
        }));

        // La facture suivante réellement validée reprend 00002, sans trou.
        assertEquals("FAC-2026-00002", attribuerDansTransaction(service, 2026));
    }

    @Test
    void remet_le_compteur_a_zero_au_changement_d_annee(@TempDir Path tempDir) {
        NumeroFactureService service = demarrer(tempDir);

        assertEquals("FAC-2025-00001", attribuerDansTransaction(service, 2025));
        assertEquals("FAC-2025-00002", attribuerDansTransaction(service, 2025));

        // Nouvelle année : la séquence repart à 00001.
        assertEquals("FAC-2026-00001", attribuerDansTransaction(service, 2026));

        // Les deux années restent indépendantes.
        assertEquals("FAC-2025-00003", attribuerDansTransaction(service, 2025));
        assertEquals("FAC-2026-00002", attribuerDansTransaction(service, 2026));
    }
}
