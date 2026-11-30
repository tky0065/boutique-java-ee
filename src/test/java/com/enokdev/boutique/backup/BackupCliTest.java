package com.enokdev.boutique.backup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests de la CLI de restauration « en une commande » : la logique (list /
 * restore / usage / index invalide) est testée ; l'enrobage Windows
 * {@code restore-boutique.bat} relève du test manuel sur Windows.
 */
class BackupCliTest {

    private Map<String, String> env(Path dir) {
        return Map.of(
                "BOUTIQUE_DB_URL", "jdbc:h2:file:" + dir.resolve("data/boutique").toAbsolutePath(),
                "BOUTIQUE_BACKUP_DIR", dir.resolve("backups").toAbsolutePath().toString());
    }

    private void seed(Path dir) throws IOException {
        Path db = dir.resolve("data/boutique.mv.db");
        Files.createDirectories(db.getParent());
        Files.write(db, "COURANT".getBytes());
        Path backups = dir.resolve("backups");
        Files.createDirectories(backups);
        Files.write(backups.resolve("boutique-20260601-120000.mv.db"), "VIEUX".getBytes());
        Files.write(backups.resolve("boutique-20260610-120000.mv.db"), "RECENT".getBytes());
    }

    private String run(String[] args, Path dir, int expectedCode) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int code = BackupCli.run(args, env(dir), new PrintStream(buffer, true, StandardCharsets.UTF_8));
        assertEquals(expectedCode, code, "code de retour; sortie=" + buffer);
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void list_afficheLesSauvegardesNumerotees(@TempDir Path dir) throws IOException {
        seed(dir);
        String out = run(new String[]{"list"}, dir, 0);
        assertTrue(out.contains("boutique-20260601-120000.mv.db"));
        assertTrue(out.contains("boutique-20260610-120000.mv.db"));
        assertTrue(out.contains(" 1)"), "liste numérotée attendue");
    }

    @Test
    void restore_parIndex_remetLaBaseDansLEtatChoisi(@TempDir Path dir) throws IOException {
        seed(dir);
        // index 1 = la plus récente (RECENT)
        run(new String[]{"restore", "1"}, dir, 0);
        assertArrayEquals("RECENT".getBytes(), Files.readAllBytes(dir.resolve("data/boutique.mv.db")));
    }

    @Test
    void restore_indexInvalide_codeErreur(@TempDir Path dir) throws IOException {
        seed(dir);
        String out = run(new String[]{"restore", "99"}, dir, 1);
        assertTrue(out.toLowerCase().contains("erreur") || out.toLowerCase().contains("invalide"));
    }

    @Test
    void sansArgument_afficheUsageEtCodeNonZero(@TempDir Path dir) throws IOException {
        seed(dir);
        String out = run(new String[]{}, dir, 2);
        assertTrue(out.toLowerCase().contains("usage"));
    }

    @Test
    void dir_permetDeListerDepuisUnAutreDossier(@TempDir Path dir) throws IOException {
        seed(dir);
        // Dossier alternatif (ex. copie USB) distinct du BOUTIQUE_BACKUP_DIR.
        Path usb = dir.resolve("usb");
        Files.createDirectories(usb);
        Files.write(usb.resolve("boutique-20260520-120000.mv.db"), "USB".getBytes());

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int code = BackupCli.run(new String[]{"--dir", usb.toString(), "list"}, env(dir),
                new PrintStream(buffer, true, StandardCharsets.UTF_8));
        String out = buffer.toString(StandardCharsets.UTF_8);

        assertEquals(0, code);
        assertTrue(out.contains("boutique-20260520-120000.mv.db"), out);
        // Ne doit PAS lister les sauvegardes du dossier local.
        assertTrue(!out.contains("boutique-20260610-120000.mv.db"), out);
    }

    @Test
    void backup_creeUneSauvegarde(@TempDir Path dir) throws IOException {
        seed(dir);
        int before = dir.resolve("backups").toFile().list().length;
        run(new String[]{"backup"}, dir, 0);
        int after = dir.resolve("backups").toFile().list().length;
        assertNotEquals(before, after, "une nouvelle sauvegarde doit apparaître");
    }
}
