package com.enokdev.boutique.backup;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test d'intégration sur une <strong>vraie base H2 fichier ouverte</strong> :
 * on sauvegarde pendant que la base est ouverte par une connexion (comme en
 * production avec {@code DB_CLOSE_DELAY=-1}), après un {@code CHECKPOINT SYNC}
 * pour garantir la cohérence, puis on restaure et on vérifie le contenu par
 * {@code SELECT}. Couvre le scénario clé signalé en revue (copie à chaud).
 *
 * <p>La restauration se fait base fermée ({@code SHUTDOWN}) : le fichier ne doit
 * pas être ouvert pendant l'écrasement.</p>
 */
class BackupH2IntegrationTest {

    private String url(Path dbBase) {
        return "jdbc:h2:file:" + dbBase.toAbsolutePath() + ";DB_CLOSE_DELAY=-1";
    }

    @Test
    void sauvegardeAChaudPuisRestauration_remetLesDonnees(@TempDir Path dir) throws Exception {
        Path dbBase = dir.resolve("data/boutique");
        Path dbFile = Paths.get(dbBase.toAbsolutePath() + ".mv.db");
        String url = url(dbBase);

        BackupEngine engine = new BackupEngine(dbFile, dir.resolve("backups"), 30, Clock.systemDefaultZone());

        // 1. Base ouverte : creer une donnee "v1", forcer l'ecriture disque.
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             Statement st = conn.createStatement()) {
            st.execute("CREATE TABLE produit(id INT PRIMARY KEY, nom VARCHAR(50))");
            st.execute("INSERT INTO produit VALUES (1, 'v1')");
            st.execute("CHECKPOINT SYNC");

            // 2. Sauvegarde PENDANT que la base est ouverte.
            BackupInfo backup = engine.performBackup().orElseThrow();
            assertTrue(backup.sizeBytes() > 0, "la sauvegarde a chaud doit produire un fichier non vide");

            // 3. Modifier la donnee ("v2") puis fermer proprement la base.
            st.execute("UPDATE produit SET nom = 'v2' WHERE id = 1");
            st.execute("CHECKPOINT SYNC");
            st.execute("SHUTDOWN");
        }

        // 4. Base fermee : restaurer la sauvegarde (etat "v1").
        engine.restore(null, 1);

        // 5. Rouvrir et verifier que la donnee est revenue a "v1".
        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT nom FROM produit WHERE id = 1")) {
            assertTrue(rs.next(), "la ligne doit exister apres restauration");
            assertEquals("v1", rs.getString(1), "la base doit etre revenue a l'etat sauvegarde");
            st.execute("SHUTDOWN");
        }
    }
}
