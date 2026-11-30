package com.enokdev.boutique.backup;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Vérifie que l'emplacement du fichier H2 et le dossier des sauvegardes sont
 * bien <em>dérivés</em> de l'URL JDBC externalisée (issue #2), sans codage en
 * dur, pour les deux dispositions réelles : chemin relatif de dev et chemin
 * absolu Windows (C:\Boutique\data).
 */
class BackupPathsTest {

    @Test
    void deriveLeFichierEtLeDossierDepuisUneUrlRelative() {
        BackupPaths p = BackupPaths
                .fromJdbcUrl("jdbc:h2:file:./data/boutique;DB_CLOSE_DELAY=-1", null)
                .orElseThrow();

        assertTrue(p.dbFile().toString().replace('\\', '/').endsWith("data/boutique.mv.db"),
                "dbFile=" + p.dbFile());
        assertEquals("backups", p.backupDir().getFileName().toString());
        assertEquals("boutique", p.baseName());
    }

    @Test
    void dossierBackupsEstFrereDuDossierData_cheminWindows() {
        BackupPaths p = BackupPaths
                .fromJdbcUrl("jdbc:h2:file:C:/Boutique/data/boutique;DB_CLOSE_DELAY=-1", null)
                .orElseThrow();

        assertEquals("boutique.mv.db", p.dbFile().getFileName().toString());
        // backups est frère de data : .../Boutique/backups
        String backup = p.backupDir().toString().replace('\\', '/');
        assertTrue(backup.endsWith("Boutique/backups"), "backupDir=" + backup);
    }

    @Test
    void surchargeDuDossierDeSauvegarde() {
        BackupPaths p = BackupPaths
                .fromJdbcUrl("jdbc:h2:file:./data/boutique", "/tmp/mes-backups")
                .orElseThrow();

        assertEquals("/tmp/mes-backups", p.backupDir().toString().replace('\\', '/'));
    }

    @Test
    void baseEnMemoireNaPasDeFichierASauvegarder() {
        Optional<BackupPaths> p = BackupPaths.fromJdbcUrl("jdbc:h2:mem:test", null);
        assertFalse(p.isPresent());
    }

    @Test
    void urlNulleOuSansFichier() {
        assertFalse(BackupPaths.fromJdbcUrl(null, null).isPresent());
        assertFalse(BackupPaths.fromJdbcUrl("jdbc:postgresql://localhost/x", null).isPresent());
    }
}
