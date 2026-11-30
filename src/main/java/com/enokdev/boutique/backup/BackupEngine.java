package com.enokdev.boutique.backup;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cœur de la sauvegarde/restauration, <strong>sans Spring</strong> : copie
 * horodatée du fichier H2, rétention, liste et restauration. Entièrement
 * testable sur un répertoire temporaire ; un {@link Clock} injecté rend les
 * décisions de date déterministes.
 */
public final class BackupEngine {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final Path dbFile;
    private final Path backupDir;
    private final int retentionDays;
    private final Clock clock;
    private final String baseName;
    private final Pattern backupPattern;
    private final Pattern preRestorePattern;

    public BackupEngine(Path dbFile, Path backupDir, int retentionDays, Clock clock) {
        this.dbFile = dbFile;
        this.backupDir = backupDir;
        this.retentionDays = retentionDays > 0 ? retentionDays : 30;
        this.clock = clock;
        String name = dbFile.getFileName().toString();
        this.baseName = name.endsWith(BackupPaths.DB_SUFFIX)
                ? name.substring(0, name.length() - BackupPaths.DB_SUFFIX.length())
                : name;
        this.backupPattern = Pattern.compile(
                Pattern.quote(baseName) + "-(\\d{8})-(\\d{6})" + Pattern.quote(BackupPaths.DB_SUFFIX));
        this.preRestorePattern = Pattern.compile(
                Pattern.quote(baseName) + "-pre-restore-(\\d{8})-(\\d{6})" + Pattern.quote(BackupPaths.DB_SUFFIX));
    }

    public Path dbFile() {
        return dbFile;
    }

    public Path backupDir() {
        return backupDir;
    }

    /** Nom horodaté d'une sauvegarde pour l'instant donné (zone du {@link Clock}). */
    String backupFileName(Instant instant) {
        String ts = STAMP.withZone(clock.getZone()).format(instant);
        return baseName + "-" + ts + BackupPaths.DB_SUFFIX;
    }

    /**
     * @return vrai s'il n'existe aucune sauvegarde datée d'aujourd'hui. Décision
     * déterministe au cœur des critères d'acceptation (une sauvegarde par jour).
     */
    public boolean shouldBackupToday() {
        LocalDate today = LocalDate.now(clock);
        return listBackups().stream().noneMatch(b -> b.date().equals(today));
    }

    /**
     * Copie le fichier H2 courant dans {@code backups/} sous un nom horodaté,
     * puis purge les sauvegardes au-delà de la rétention.
     *
     * @return la sauvegarde créée, ou vide si la base n'existe pas encore
     */
    public Optional<BackupInfo> performBackup() {
        if (!Files.exists(dbFile)) {
            return Optional.empty();
        }
        Path tmp = null;
        try {
            Files.createDirectories(backupDir);
            Instant now = clock.instant();
            Path target = backupDir.resolve(backupFileName(now));
            tmp = backupDir.resolve(target.getFileName().toString() + ".tmp");
            Files.copy(dbFile, tmp, StandardCopyOption.REPLACE_EXISTING);
            move(tmp, target);
            tmp = null;
            BackupInfo info = toInfo(target);
            // La sauvegarde a réussi : une purge en échec ne doit pas la masquer
            // ni empêcher les copies externe/cloud qui suivent (best-effort).
            purgeQuietly();
            return Optional.of(info);
        } catch (IOException e) {
            if (tmp != null) {
                try {
                    Files.deleteIfExists(tmp);
                } catch (IOException ignored) {
                    // nettoyage best-effort du fichier temporaire
                }
            }
            throw new UncheckedIOException("Échec de la sauvegarde de " + dbFile, e);
        }
    }

    private void purgeQuietly() {
        try {
            purge();
        } catch (RuntimeException ignored) {
            // La purge est best-effort : la sauvegarde elle-même a réussi.
        }
    }

    /** Liste les sauvegardes horodatées, la plus récente d'abord. */
    public List<BackupInfo> listBackups() {
        if (!Files.isDirectory(backupDir)) {
            return List.of();
        }
        List<BackupInfo> result = new ArrayList<>();
        try (var stream = Files.newDirectoryStream(backupDir)) {
            for (Path p : stream) {
                Matcher m = backupPattern.matcher(p.getFileName().toString());
                if (m.matches()) {
                    result.add(toInfo(p, m.group(1), m.group(2)));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de lister " + backupDir, e);
        }
        result.sort(Comparator.comparing(BackupInfo::createdAt).reversed());
        return result;
    }

    public Optional<BackupInfo> latestBackup() {
        List<BackupInfo> all = listBackups();
        return all.isEmpty() ? Optional.empty() : Optional.of(all.get(0));
    }

    /**
     * Supprime les sauvegardes (horodatées <em>et</em> copies de pré-restauration)
     * dont la date dépasse la rétention, c.-à-d. {@code date <= aujourd'hui -
     * rétention}. Avec une rétention de 30 jours, on conserve les 30 derniers
     * jours (aujourd'hui inclus) et on purge le 30ᵉ jour et au-delà.
     *
     * @return le nombre de fichiers supprimés
     */
    public int purge() {
        if (!Files.isDirectory(backupDir)) {
            return 0;
        }
        LocalDate cutoff = LocalDate.now(clock).minusDays(retentionDays);
        int deleted = 0;
        try (var stream = Files.newDirectoryStream(backupDir)) {
            for (Path p : stream) {
                LocalDate date = dateOf(p.getFileName().toString());
                if (date != null && !date.isAfter(cutoff)) {
                    Files.deleteIfExists(p);
                    deleted++;
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de purger " + backupDir, e);
        }
        return deleted;
    }

    /** Date encodée dans le nom d'une sauvegarde ou d'une copie pré-restauration, sinon null. */
    private LocalDate dateOf(String fileName) {
        Matcher m = backupPattern.matcher(fileName);
        if (m.matches()) {
            return LocalDate.parse(m.group(1), DateTimeFormatter.BASIC_ISO_DATE);
        }
        Matcher pr = preRestorePattern.matcher(fileName);
        if (pr.matches()) {
            return LocalDate.parse(pr.group(1), DateTimeFormatter.BASIC_ISO_DATE);
        }
        return null;
    }

    /**
     * @return vrai si la base a changé depuis la dernière sauvegarde (ou si
     * aucune sauvegarde n'existe), faux sinon. Permet d'éviter un doublon à la
     * fermeture quand rien n'a changé.
     */
    public boolean dbChangedSinceLastBackup() {
        if (!Files.exists(dbFile)) {
            return false;
        }
        Optional<BackupInfo> latest = latestBackup();
        if (latest.isEmpty()) {
            return true;
        }
        Path backup = backupDir.resolve(latest.get().fileName());
        try {
            if (Files.size(dbFile) != Files.size(backup)) {
                return true;
            }
            return Files.getLastModifiedTime(dbFile).toInstant()
                    .isAfter(Files.getLastModifiedTime(backup).toInstant());
        } catch (IOException e) {
            // En cas de doute, préférer sauvegarder.
            return true;
        }
    }

    /**
     * Restaure la base à partir d'une sauvegarde choisie (par nom ou par index
     * 1-based dans {@link #listBackups()}). La base courante est d'abord copiée
     * en {@code <base>-pre-restore-<horodate>.mv.db} (filet de sécurité).
     *
     * @return le nom du fichier restauré
     * @throws IllegalArgumentException si la cible est introuvable / l'index invalide
     */
    public String restore(String fileNameOrNull, int indexOrNeg) {
        Path target = resolveTarget(fileNameOrNull, indexOrNeg);
        try {
            Files.createDirectories(backupDir);
            // Filet de sécurité : sauvegarder l'état courant avant écrasement.
            if (Files.exists(dbFile)) {
                String stamp = STAMP.withZone(clock.getZone()).format(clock.instant());
                Path safety = backupDir.resolve(baseName + "-pre-restore-" + stamp + BackupPaths.DB_SUFFIX);
                Files.copy(dbFile, safety, StandardCopyOption.REPLACE_EXISTING);
            }
            Path parent = dbFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            // Restauration atomique : écrire à côté puis déplacer sur la base,
            // afin qu'une interruption ne laisse pas une base à moitié écrasée.
            Path tmp = dbFile.resolveSibling(dbFile.getFileName() + ".restore-tmp");
            Files.copy(target, tmp, StandardCopyOption.REPLACE_EXISTING);
            move(tmp, dbFile);
            return target.getFileName().toString();
        } catch (IOException e) {
            throw new UncheckedIOException("Échec de la restauration depuis " + target, e);
        }
    }

    private Path resolveTarget(String fileNameOrNull, int indexOrNeg) {
        if (fileNameOrNull != null && !fileNameOrNull.isBlank()) {
            String fn = fileNameOrNull.trim();
            // Refuser toute traversée de chemin : un nom de sauvegarde simple seulement.
            if (fn.contains("/") || fn.contains("\\") || fn.contains("..")) {
                throw new IllegalArgumentException("Nom de sauvegarde invalide : " + fn);
            }
            Path candidate = backupDir.resolve(fn);
            if (!Files.exists(candidate)) {
                throw new IllegalArgumentException("Sauvegarde introuvable : " + fileNameOrNull);
            }
            return candidate;
        }
        List<BackupInfo> all = listBackups();
        if (indexOrNeg < 1 || indexOrNeg > all.size()) {
            throw new IllegalArgumentException(
                    "Index de sauvegarde invalide : " + indexOrNeg + " (disponibles : 1.." + all.size() + ")");
        }
        return backupDir.resolve(all.get(indexOrNeg - 1).fileName());
    }

    private void move(Path tmp, Path target) throws IOException {
        try {
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException atomicUnsupported) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private BackupInfo toInfo(Path p) throws IOException {
        Matcher m = backupPattern.matcher(p.getFileName().toString());
        if (m.matches()) {
            return toInfo(p, m.group(1), m.group(2));
        }
        // Fichier hors motif (ex. pré-restauration) : date via mtime.
        FileTime ft = Files.getLastModifiedTime(p);
        return new BackupInfo(p.getFileName().toString(), ft.toInstant(), Files.size(p),
                LocalDate.ofInstant(ft.toInstant(), clock.getZone()));
    }

    private BackupInfo toInfo(Path p, String day, String time) {
        LocalDate date = LocalDate.parse(day, DateTimeFormatter.BASIC_ISO_DATE);
        Instant createdAt = date.atTime(
                        Integer.parseInt(time.substring(0, 2)),
                        Integer.parseInt(time.substring(2, 4)),
                        Integer.parseInt(time.substring(4, 6)))
                .atZone(clock.getZone()).toInstant();
        long size;
        try {
            size = Files.size(p);
        } catch (IOException e) {
            size = 0L;
        }
        return new BackupInfo(p.getFileName().toString(), createdAt, size, date);
    }
}
