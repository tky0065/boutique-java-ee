package com.enokdev.boutique.backup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests d'orchestration du service de sauvegarde : copie externe (présente /
 * absente avec avertissement), copie cloud selon la connectivité, et rattrapage
 * au démarrage. Construction directe (sans contexte Spring), sur répertoires
 * temporaires.
 */
class BackupServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-15T10:00:00Z"), ZoneId.of("UTC"));

    private BackupEngine engineWithDb(Path dir) throws IOException {
        Path db = dir.resolve("data/boutique.mv.db");
        Files.createDirectories(db.getParent());
        Files.write(db, "DONNEES".getBytes());
        return new BackupEngine(db, dir.resolve("backups"), 30, CLOCK);
    }

    @Test
    void copieExterne_quandDossierPresent_etAucunAvertissement(@TempDir Path dir) throws IOException {
        BackupEngine engine = engineWithDb(dir);
        Path external = Files.createDirectories(dir.resolve("usb"));
        BackupService service = new BackupService(engine, external, null, () -> false);

        BackupInfo info = service.performBackupNow().orElseThrow();

        assertTrue(Files.exists(external.resolve(info.fileName())), "copie externe attendue");
        assertTrue(service.externalWarning().isEmpty());
    }

    @Test
    void copieExterne_quandDossierAbsent_sauvegardeLocaleOkMaisAvertissement(@TempDir Path dir) throws IOException {
        BackupEngine engine = engineWithDb(dir);
        Path externalAbsent = dir.resolve("usb-debranchee");
        BackupService service = new BackupService(engine, externalAbsent, null, () -> false);

        BackupInfo info = service.performBackupNow().orElseThrow();

        // La sauvegarde locale a bien eu lieu.
        assertTrue(Files.exists(dir.resolve("backups").resolve(info.fileName())));
        // Mais pas la copie externe, et un avertissement est expose.
        assertFalse(Files.exists(externalAbsent.resolve(info.fileName())));
        assertTrue(service.externalWarning().isPresent());
    }

    @Test
    void copieCloud_ignoreeHorsLigne_effectueeEnLigne(@TempDir Path dir) throws IOException {
        Path cloud = Files.createDirectories(dir.resolve("cloud"));

        // Hors-ligne : pas de copie.
        BackupEngine e1 = engineWithDb(dir.resolve("a"));
        BackupService offline = new BackupService(e1, null, cloud, () -> false);
        BackupInfo i1 = offline.performBackupNow().orElseThrow();
        assertFalse(Files.exists(cloud.resolve(i1.fileName())));

        // En ligne : copie effectuee.
        BackupEngine e2 = engineWithDb(dir.resolve("b"));
        BackupService online = new BackupService(e2, null, cloud, () -> true);
        BackupInfo i2 = online.performBackupNow().orElseThrow();
        assertTrue(Files.exists(cloud.resolve(i2.fileName())));
    }

    @Test
    void catchUpOnStartup_sauvegardeSeulementSiAucuneAujourdhui(@TempDir Path dir) throws IOException {
        BackupEngine engine = engineWithDb(dir);
        BackupService service = new BackupService(engine, null, null, () -> false);

        service.catchUpOnStartup();
        int afterFirst = service.listBackups().size();
        service.catchUpOnStartup(); // deja une sauvegarde aujourd'hui => pas de seconde
        int afterSecond = service.listBackups().size();

        assertTrue(afterFirst >= 1);
        assertTrue(afterSecond == afterFirst, "aucune sauvegarde supplementaire le meme jour");
    }

    @Test
    void serviceInactif_quandUrlSansFichier(@TempDir Path dir) {
        BackupService service = new BackupService((BackupEngine) null, null, null, () -> false);
        assertFalse(service.isActive());
        assertTrue(service.performBackupNow().isEmpty());
        assertTrue(service.listBackups().isEmpty());
    }
}
