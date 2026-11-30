package com.enokdev.boutique.backup;

import java.io.PrintStream;
import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Restauration (et sauvegarde) <strong>en une commande</strong>, en pur JDK :
 * aucune dépendance, exécutable avec le seul JRE embarqué, <em>sans Tomcat</em>.
 * Lit la même configuration que l'application ({@code BOUTIQUE_DB_URL},
 * {@code BOUTIQUE_BACKUP_DIR}) pour retrouver la base et le dossier des
 * sauvegardes.
 *
 * <p>Usage :</p>
 * <pre>
 *   java ... BackupCli list                 # liste numérotée des sauvegardes
 *   java ... BackupCli restore &lt;n&gt;          # restaure la sauvegarde n° n
 *   java ... BackupCli restore --file &lt;nom&gt;  # restaure par nom de fichier
 *   java ... BackupCli backup               # sauvegarde immédiate
 * </pre>
 *
 * <p>La restauration se fait <strong>application arrêtée</strong> (le fichier H2
 * ne doit pas être ouvert), d'où ce point d'entrée hors-serveur.</p>
 */
public final class BackupCli {

    /** URL par défaut, alignée sur {@code database.properties} (issue #2). */
    static final String DEFAULT_DB_URL = "jdbc:h2:file:./data/boutique;DB_CLOSE_DELAY=-1";

    private static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private BackupCli() {
    }

    public static void main(String[] args) {
        int code = run(args, System.getenv(), System.out);
        System.exit(code);
    }

    /**
     * @return code de retour : 0 succès, 1 erreur d'exécution, 2 usage invalide
     */
    public static int run(String[] args, Map<String, String> env, PrintStream out) {
        if (args == null || args.length == 0) {
            usage(out);
            return 2;
        }

        String backupDir = env.get("BOUTIQUE_BACKUP_DIR");
        // Option globale --dir <chemin> : restaurer depuis un autre dossier (ex.
        // la copie USB) si le disque local est perdu.
        if (args.length >= 2 && "--dir".equals(args[0])) {
            backupDir = args[1];
            args = Arrays.copyOfRange(args, 2, args.length);
            if (args.length == 0) {
                usage(out);
                return 2;
            }
        }

        String dbUrl = orDefault(env.get("BOUTIQUE_DB_URL"), DEFAULT_DB_URL);
        int retention = parseInt(env.get("BOUTIQUE_BACKUP_RETENTION_DAYS"), 30);

        Optional<BackupPaths> paths = BackupPaths.fromJdbcUrl(dbUrl, backupDir);
        if (paths.isEmpty()) {
            out.println("Aucune base fichier à sauvegarder (URL : " + dbUrl + ").");
            return 1;
        }
        BackupEngine engine = new BackupEngine(paths.get().dbFile(), paths.get().backupDir(),
                retention, Clock.systemDefaultZone());

        String command = args[0].toLowerCase();
        switch (command) {
            case "list":
                return doList(engine, out);
            case "restore":
                return doRestore(engine, args, out);
            case "backup":
                return doBackup(engine, out);
            default:
                usage(out);
                return 2;
        }
    }

    private static int doList(BackupEngine engine, PrintStream out) {
        List<BackupInfo> backups = engine.listBackups();
        if (backups.isEmpty()) {
            out.println("Aucune sauvegarde disponible dans " + engine.backupDir());
            return 0;
        }
        out.println("Sauvegardes disponibles (" + engine.backupDir() + ") :");
        int i = 1;
        for (BackupInfo b : backups) {
            out.printf("  %2d) %s   %s   %d Ko%n",
                    i++, DISPLAY.format(b.createdAt()), b.fileName(), Math.max(1, b.sizeBytes() / 1024));
        }
        return 0;
    }

    private static int doRestore(BackupEngine engine, String[] args, PrintStream out) {
        try {
            String restored;
            if (args.length >= 3 && "--file".equalsIgnoreCase(args[1])) {
                restored = engine.restore(args[2], -1);
            } else if (args.length >= 2) {
                int index = parseInt(args[1], -1);
                if (index < 1) {
                    out.println("Index invalide : " + args[1]);
                    return 1;
                }
                restored = engine.restore(null, index);
            } else {
                out.println("Préciser le numéro de la sauvegarde : restore <n>  (ou  restore --file <nom>)");
                return 2;
            }
            out.println("Base restaurée depuis : " + restored);
            out.println("Une copie de l'état précédent a été conservée (fichier *-pre-restore-*).");
            out.println("Vous pouvez relancer l'application.");
            return 0;
        } catch (IllegalArgumentException e) {
            out.println("Erreur : " + e.getMessage());
            return 1;
        } catch (RuntimeException e) {
            out.println("Échec de la restauration : " + e.getMessage());
            return 1;
        }
    }

    private static int doBackup(BackupEngine engine, PrintStream out) {
        Optional<BackupInfo> info = engine.performBackup();
        if (info.isPresent()) {
            out.println("Sauvegarde créée : " + info.get().fileName());
            return 0;
        }
        out.println("Aucune base à sauvegarder (fichier introuvable : " + engine.dbFile() + ").");
        return 1;
    }

    private static void usage(PrintStream out) {
        out.println("Boutique - sauvegarde / restauration");
        out.println("Usage :");
        out.println("  [--dir <dossier>] list            liste les sauvegardes disponibles");
        out.println("  [--dir <dossier>] restore <n>     restaure la sauvegarde numéro n");
        out.println("  [--dir <dossier>] restore --file <nom>   restaure par nom de fichier");
        out.println("  backup                            crée une sauvegarde immédiate");
        out.println();
        out.println("  --dir permet de restaurer depuis un autre dossier (ex. la copie USB).");
    }

    private static String orDefault(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value;
    }

    private static int parseInt(String value, int fallback) {
        try {
            return (value == null || value.isBlank()) ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
