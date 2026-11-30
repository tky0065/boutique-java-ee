package com.enokdev.boutique.backup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests du moteur de sauvegarde/restauration, exclusivement sur un répertoire
 * temporaire (jamais les vraies données). Le {@link Clock} est figé pour rendre
 * les décisions de date déterministes — on ne peut pas planifier un vrai minuit
 * ici, on teste donc la logique de décision.
 */
class BackupEngineTest {

    private static final ZoneId ZONE = ZoneId.of("UTC");
    // 2026-06-15T10:00:00Z
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-15T10:00:00Z"), ZONE);

    private BackupEngine engine(Path dir) {
        return new BackupEngine(dir.resolve("data/boutique.mv.db"), dir.resolve("backups"), 30, CLOCK);
    }

    private Path writeDb(Path dir, byte[] content) throws IOException {
        Path db = dir.resolve("data/boutique.mv.db");
        Files.createDirectories(db.getParent());
        Files.write(db, content);
        return db;
    }

    private String name(LocalDate day) {
        return "boutique-" + day.format(DateTimeFormatter.BASIC_ISO_DATE) + "-120000.mv.db";
    }

    @Test
    void performBackup_creeUnFichierHorodateEtLeDossier(@TempDir Path dir) throws IOException {
        byte[] content = "DONNEES".getBytes();
        writeDb(dir, content);
        BackupEngine engine = engine(dir);

        BackupInfo info = engine.performBackup().orElseThrow();

        Path backup = dir.resolve("backups").resolve(info.fileName());
        assertTrue(Files.exists(backup));
        assertEquals("boutique-20260615-100000.mv.db", info.fileName());
        assertArrayEquals(content, Files.readAllBytes(backup));
    }

    @Test
    void performBackup_baseAbsente_renvoieVide(@TempDir Path dir) {
        BackupEngine engine = engine(dir);
        assertTrue(engine.performBackup().isEmpty());
    }

    @Test
    void shouldBackupToday_vraiSansSauvegarde_fauxApres(@TempDir Path dir) throws IOException {
        writeDb(dir, "x".getBytes());
        BackupEngine engine = engine(dir);

        assertTrue(engine.shouldBackupToday());
        engine.performBackup();
        assertFalse(engine.shouldBackupToday());
    }

    @Test
    void purge_supprimeAuDela30jours_conserveRecent(@TempDir Path dir) throws IOException {
        Path backups = dir.resolve("backups");
        Files.createDirectories(backups);
        Path vieux = backups.resolve(name(LocalDate.of(2026, 5, 6)));   // 40 j avant
        Path recent = backups.resolve(name(LocalDate.of(2026, 6, 5)));  // 10 j avant
        Files.write(vieux, "a".getBytes());
        Files.write(recent, "b".getBytes());
        BackupEngine engine = engine(dir);

        int deleted = engine.purge();

        assertEquals(1, deleted);
        assertFalse(Files.exists(vieux));
        assertTrue(Files.exists(recent));
    }

    @Test
    void purge_valeurLimite_supprimeLe30eJourConserveLe29e(@TempDir Path dir) throws IOException {
        Path backups = dir.resolve("backups");
        Files.createDirectories(backups);
        Path jour30 = backups.resolve(name(LocalDate.of(2026, 5, 16)));  // aujourd'hui - 30
        Path jour29 = backups.resolve(name(LocalDate.of(2026, 5, 17)));  // aujourd'hui - 29
        Files.write(jour30, "a".getBytes());
        Files.write(jour29, "b".getBytes());
        BackupEngine engine = engine(dir);

        engine.purge();

        assertFalse(Files.exists(jour30), "le 30e jour doit etre purge");
        assertTrue(Files.exists(jour29), "le 29e jour doit etre conserve");
    }

    @Test
    void purge_supprimeAussiLesCopiesPreRestaurationAnciennes(@TempDir Path dir) throws IOException {
        Path backups = dir.resolve("backups");
        Files.createDirectories(backups);
        Path vieuxPre = backups.resolve("boutique-pre-restore-20260501-120000.mv.db"); // > 30 j
        Path recentPre = backups.resolve("boutique-pre-restore-20260610-120000.mv.db"); // 5 j
        Files.write(vieuxPre, "a".getBytes());
        Files.write(recentPre, "b".getBytes());
        BackupEngine engine = engine(dir);

        engine.purge();

        assertFalse(Files.exists(vieuxPre));
        assertTrue(Files.exists(recentPre));
    }

    @Test
    void restore_nomAvecTraverseeDeChemin_refuse(@TempDir Path dir) throws IOException {
        writeDb(dir, "x".getBytes());
        BackupEngine engine = engine(dir);
        assertThrows(IllegalArgumentException.class, () -> engine.restore("../evil.mv.db", -1));
        assertThrows(IllegalArgumentException.class, () -> engine.restore("sub/evil.mv.db", -1));
    }

    @Test
    void listBackups_triPlusRecentDAbord(@TempDir Path dir) throws IOException {
        Path backups = dir.resolve("backups");
        Files.createDirectories(backups);
        Files.write(backups.resolve(name(LocalDate.of(2026, 6, 1))), "a".getBytes());
        Files.write(backups.resolve(name(LocalDate.of(2026, 6, 10))), "b".getBytes());
        BackupEngine engine = engine(dir);

        List<BackupInfo> list = engine.listBackups();

        assertEquals(2, list.size());
        assertEquals(LocalDate.of(2026, 6, 10), list.get(0).date());
        assertEquals(LocalDate.of(2026, 6, 1), list.get(1).date());
    }

    @Test
    void restore_ecraseLaBaseEtCreeUnePreRestauration(@TempDir Path dir) throws IOException {
        writeDb(dir, "COURANT".getBytes());
        Path backups = dir.resolve("backups");
        Files.createDirectories(backups);
        Path cible = backups.resolve(name(LocalDate.of(2026, 6, 10)));
        Files.write(cible, "ANCIEN".getBytes());
        BackupEngine engine = engine(dir);

        String restored = engine.restore(null, 1);

        assertEquals(cible.getFileName().toString(), restored);
        assertArrayEquals("ANCIEN".getBytes(), Files.readAllBytes(dir.resolve("data/boutique.mv.db")));
        // Un filet de sécurité contenant l'état courant doit exister.
        boolean preRestore = Files.list(backups)
                .anyMatch(p -> p.getFileName().toString().contains("pre-restore"));
        assertTrue(preRestore, "fichier pre-restore attendu");
    }

    @Test
    void restore_indexInvalide_leveException(@TempDir Path dir) throws IOException {
        writeDb(dir, "x".getBytes());
        BackupEngine engine = engine(dir);
        assertThrows(IllegalArgumentException.class, () -> engine.restore(null, 99));
    }

    @Test
    void dbChangedSinceLastBackup_fauxApresBackup_vraiApresModification(@TempDir Path dir) throws IOException {
        writeDb(dir, "AAAA".getBytes());
        BackupEngine engine = engine(dir);
        engine.performBackup();

        assertFalse(engine.dbChangedSinceLastBackup());

        // Modifier la base (taille différente) => changement détecté.
        Files.write(dir.resolve("data/boutique.mv.db"), "AAAAAAAA".getBytes());
        assertTrue(engine.dbChangedSinceLastBackup());
    }
}
