package com.enokdev.boutique.backup;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

/**
 * Dérive, à partir de l'URL JDBC H2 externalisée ({@code BOUTIQUE_DB_URL} /
 * {@code database.properties}, issue #2), l'emplacement du fichier
 * {@code boutique.mv.db} et le dossier des sauvegardes. Aucun chemin n'est codé
 * en dur : tout découle de la configuration.
 *
 * <p>Classe pure (sans Spring), entièrement testable. Les bases H2 en mémoire
 * ({@code mem:}) ou toute URL sans {@code :file:} n'ont pas de fichier à
 * sauvegarder : {@link #fromJdbcUrl} renvoie alors {@link Optional#empty()}.</p>
 */
public final class BackupPaths {

    private static final String FILE_MARKER = ":file:";
    /** Suffixe du fichier unique d'une base H2 en mode fichier. */
    public static final String DB_SUFFIX = ".mv.db";

    private final Path dbFile;
    private final Path backupDir;
    private final String baseName;

    private BackupPaths(Path dbFile, Path backupDir, String baseName) {
        this.dbFile = dbFile;
        this.backupDir = backupDir;
        this.baseName = baseName;
    }

    /**
     * @param jdbcUrl           l'URL JDBC résolue (ex.
     *                          {@code jdbc:h2:file:C:/Boutique/data/boutique;DB_CLOSE_DELAY=-1})
     * @param backupDirOverride dossier de sauvegardes explicite ({@code null}/vide =
     *                          dérivé : dossier {@code backups} frère de celui de la base)
     * @return les chemins, ou vide si l'URL ne désigne pas une base fichier
     */
    public static Optional<BackupPaths> fromJdbcUrl(String jdbcUrl, String backupDirOverride) {
        if (jdbcUrl == null) {
            return Optional.empty();
        }
        // Recherche insensible à la casse (ASCII : les indices restent valides).
        int marker = jdbcUrl.toLowerCase().indexOf(FILE_MARKER);
        if (marker < 0) {
            return Optional.empty();
        }
        String afterFile = jdbcUrl.substring(marker + FILE_MARKER.length());
        // Couper les options JDBC (;DB_CLOSE_DELAY=-1, ...)
        int semicolon = afterFile.indexOf(';');
        String rawPath = (semicolon >= 0 ? afterFile.substring(0, semicolon) : afterFile).trim();
        if (rawPath.isEmpty()) {
            return Optional.empty();
        }
        // Retirer un éventuel préfixe "./"
        while (rawPath.startsWith("./") || rawPath.startsWith(".\\")) {
            rawPath = rawPath.substring(2);
        }

        Path dbFile = Paths.get(rawPath + DB_SUFFIX);
        String baseName = Paths.get(rawPath).getFileName().toString();

        Path backupDir;
        if (backupDirOverride != null && !backupDirOverride.isBlank()) {
            backupDir = Paths.get(backupDirOverride.trim());
        } else {
            Path parent = dbFile.getParent();
            Path base;
            if (parent != null && parent.getParent() != null) {
                base = parent.getParent();           // ex. C:/Boutique (frère de data)
            } else if (parent != null) {
                base = parent;
            } else {
                base = Paths.get(".");
            }
            backupDir = base.resolve("backups");
        }

        return Optional.of(new BackupPaths(dbFile, backupDir, baseName));
    }

    public Path dbFile() {
        return dbFile;
    }

    public Path backupDir() {
        return backupDir;
    }

    /** Nom logique de la base (ex. {@code boutique}), racine des noms de sauvegardes. */
    public String baseName() {
        return baseName;
    }
}
