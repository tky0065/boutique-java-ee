package com.enokdev.boutique.backup;

import com.enokdev.boutique.config.BackupConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Vérifie que {@link BackupService} se câble réellement dans un contexte Spring
 * (constructeur {@code @Autowired} choisi sans ambiguïté, bean
 * {@link ConnectivityCheck} présent, {@code db.url} résolu via la configuration
 * externalisée), et qu'il devient actif quand l'URL désigne une base fichier.
 */
class BackupWiringTest {

    private AnnotationConfigApplicationContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
        System.clearProperty("BOUTIQUE_DB_URL");
        System.clearProperty("BOUTIQUE_BACKUP_DIR");
    }

    @Test
    void backupServiceEstCableEtActif(@TempDir Path tempDir) {
        System.setProperty("BOUTIQUE_DB_URL",
                "jdbc:h2:file:" + tempDir.resolve("data/boutique").toAbsolutePath());
        System.setProperty("BOUTIQUE_BACKUP_DIR", tempDir.resolve("backups").toString());

        context = new AnnotationConfigApplicationContext(BackupConfig.class, BackupService.class);

        BackupService service = context.getBean(BackupService.class);
        assertNotNull(service);
        assertTrue(service.isActive(), "le service devrait être actif pour une base fichier");
    }
}
