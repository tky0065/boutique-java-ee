package com.enokdev.boutique.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Vérifie la migration MySQL -> H2 (fichier embarqué) :
 * la source de données est bien H2, elle est configurée via des valeurs
 * externalisées surchargeables par variable d'environnement, et Hibernate
 * crée automatiquement le schéma dans le fichier H2.
 *
 * Le test pointe la base vers un répertoire temporaire (via la surcharge
 * {@code BOUTIQUE_DB_URL}) afin de ne pas polluer ./data.
 */
class PersistenceConfigH2Test {

    private AnnotationConfigApplicationContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
        System.clearProperty("BOUTIQUE_DB_URL");
    }

    @Test
    void demarre_sur_H2_fichier_et_cree_le_schema(@TempDir Path tempDir) throws Exception {
        // Surcharge de l'emplacement de la base via la propriété système
        // (même mécanisme que la variable d'environnement BOUTIQUE_DB_URL).
        String dbPath = tempDir.resolve("boutique-test").toAbsolutePath().toString();
        System.setProperty("BOUTIQUE_DB_URL", "jdbc:h2:file:" + dbPath);

        context = new AnnotationConfigApplicationContext(PersistenceConfig.class);

        // 1. La source de données est bien H2.
        DataSource dataSource = context.getBean(DataSource.class);
        try (Connection connection = dataSource.getConnection()) {
            String product = connection.getMetaData().getDatabaseProductName();
            assertEquals("H2", product, "La base de données devrait être H2");

            // 2. Hibernate a créé automatiquement le schéma dans le fichier H2.
            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC'")) {
                assertTrue(rs.next());
                assertTrue(rs.getInt(1) > 0,
                        "Hibernate devrait avoir créé au moins une table");
            }

            // La table de l'entité Produit doit exister.
            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES " +
                                 "WHERE TABLE_SCHEMA = 'PUBLIC' AND UPPER(TABLE_NAME) = 'PRODUIT'")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1), "La table PRODUIT devrait exister");
            }
        }

        // 3. L'EntityManagerFactory est opérationnel.
        EntityManagerFactory emf = context.getBean(EntityManagerFactory.class);
        try (EntityManager em = emf.createEntityManager()) {
            Long count = em.createQuery("select count(p) from Produit p", Long.class)
                    .getSingleResult();
            assertEquals(0L, count, "Base vierge : aucun produit attendu");
        }

        // 4. Le fichier H2 a bien été créé sur le disque.
        assertTrue(Path.of(dbPath + ".mv.db").toFile().exists(),
                "Le fichier de base H2 (.mv.db) devrait exister");
    }
}
