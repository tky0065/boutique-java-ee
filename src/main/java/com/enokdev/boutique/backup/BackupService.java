package com.enokdev.boutique.backup;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

/**
 * Orchestration Spring de la sauvegarde : triple déclencheur (minuit planifié,
 * fermeture de l'appli, rattrapage au 1er démarrage du jour), copie externe
 * (USB/dossier) et copie cloud optionnelle. S'appuie sur {@link BackupEngine}
 * pour toute la logique de fichiers.
 *
 * <p>Le chemin de la base est <strong>dérivé</strong> de {@code db.url}
 * (BOUTIQUE_DB_URL, issue #2) ; rien n'est codé en dur. Si l'URL ne désigne pas
 * une base fichier (ex. {@code mem:}) ou si {@code backup.enabled=false}, le
 * service est inactif.</p>
 */
@Service
@Log4j2
public class BackupService implements DisposableBean {

    private final BackupEngine engine;
    private final Path externalDir;
    private final Path cloudDir;
    private final ConnectivityCheck connectivity;

    /** Constructeur Spring : construit le moteur à partir de la configuration. */
    @Autowired
    public BackupService(Environment env, ConnectivityCheck connectivity) {
        this.connectivity = connectivity;

        boolean enabled = Boolean.parseBoolean(env.getProperty("backup.enabled", "true"));
        String dbUrl = env.getProperty("db.url");
        String backupDirOverride = trimToNull(env.getProperty("backup.dir"));
        int retention = parseInt(env.getProperty("backup.retention.days"), 30);

        this.externalDir = toPath(env.getProperty("backup.external.dir"));
        this.cloudDir = toPath(env.getProperty("backup.cloud.dir"));

        BackupEngine built = null;
        if (enabled) {
            Optional<BackupPaths> paths = BackupPaths.fromJdbcUrl(dbUrl, backupDirOverride);
            if (paths.isPresent()) {
                built = new BackupEngine(paths.get().dbFile(), paths.get().backupDir(),
                        retention, Clock.systemDefaultZone());
                log.info("Sauvegarde active : base={} dossier={}",
                        paths.get().dbFile(), paths.get().backupDir());
            } else {
                log.warn("Sauvegarde inactive : db.url ne désigne pas une base fichier ({})", dbUrl);
            }
        } else {
            log.info("Sauvegarde désactivée (backup.enabled=false)");
        }
        this.engine = built;
    }

    /** Constructeur de test : moteur et dossiers fournis directement. */
    public BackupService(BackupEngine engine, Path externalDir, Path cloudDir, ConnectivityCheck connectivity) {
        this.engine = engine;
        this.externalDir = externalDir;
        this.cloudDir = cloudDir;
        this.connectivity = connectivity;
    }

    public boolean isActive() {
        return engine != null;
    }

    // ---- Déclencheurs ------------------------------------------------------

    /** (a) Tâche planifiée à 00h00 (si le PC est allumé). */
    @Scheduled(cron = "0 0 0 * * *")
    public void scheduledMidnightBackup() {
        if (engine == null) {
            return;
        }
        log.info("Sauvegarde planifiée (00h00)");
        performBackup();
    }

    /** (c) Rattrapage au 1er démarrage du jour si aucune sauvegarde n'existe. */
    @EventListener(ContextRefreshedEvent.class)
    public void catchUpOnStartup() {
        if (engine == null) {
            return;
        }
        if (engine.shouldBackupToday()) {
            log.info("Aucune sauvegarde aujourd'hui : rattrapage au démarrage");
            performBackup();
        }
    }

    /**
     * (b) À la fermeture de l'appli (fermeture du contexte Spring au stop /
     * undeploy Tomcat), si la base a changé depuis la dernière sauvegarde.
     */
    @Override
    public void destroy() {
        backupOnShutdown();
    }

    public void backupOnShutdown() {
        if (engine == null) {
            return;
        }
        if (engine.dbChangedSinceLastBackup()) {
            log.info("Sauvegarde à la fermeture");
            performBackup();
        }
    }

    // ---- API pour la page admin -------------------------------------------

    /** Déclenche une sauvegarde immédiate (bouton « Sauvegarder maintenant »). */
    public Optional<BackupInfo> performBackupNow() {
        if (engine == null) {
            return Optional.empty();
        }
        return performBackup();
    }

    public List<BackupInfo> listBackups() {
        return engine == null ? List.of() : engine.listBackups();
    }

    /**
     * @return un avertissement si le dossier externe (USB/dossier) est
     * configuré mais actuellement absent ; vide sinon.
     */
    public Optional<String> externalWarning() {
        if (externalDir == null) {
            return Optional.empty();
        }
        if (!Files.isDirectory(externalDir)) {
            return Optional.of("Le dossier de copie externe est configuré (" + externalDir
                    + ") mais introuvable : les sauvegardes n'y sont pas copiées. "
                    + "Branchez le support (clé USB) ou corrigez le chemin.");
        }
        return Optional.empty();
    }

    // ---- Interne -----------------------------------------------------------

    private Optional<BackupInfo> performBackup() {
        Optional<BackupInfo> info = engine.performBackup();
        info.ifPresent(this::afterBackup);
        return info;
    }

    /** Copies externe et cloud, chacune best-effort et non bloquante. */
    private void afterBackup(BackupInfo info) {
        Path source = engine.backupDir().resolve(info.fileName());

        if (externalDir != null) {
            if (Files.isDirectory(externalDir)) {
                copyTo(source, externalDir, info.fileName(), "externe");
            } else {
                log.warn("Dossier de copie externe absent, copie ignorée : {}", externalDir);
            }
        }

        if (cloudDir != null) {
            if (connectivity != null && connectivity.isOnline()) {
                copyTo(source, cloudDir, info.fileName(), "cloud");
            } else {
                log.info("Hors-ligne ou cloud non disponible : copie cloud ignorée");
            }
        }
    }

    private void copyTo(Path source, Path targetDir, String fileName, String label) {
        try {
            Files.createDirectories(targetDir);
            Files.copy(source, targetDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
            log.info("Sauvegarde copiée ({}) vers {}", label, targetDir);
        } catch (IOException e) {
            // Best-effort : un échec de copie externe/cloud ne doit pas faire
            // échouer la sauvegarde locale déjà réussie.
            log.warn("Échec de la copie {} vers {} : {}", label, targetDir, e.getMessage());
        }
    }

    private static Path toPath(String value) {
        String v = trimToNull(value);
        return v == null ? null : Paths.get(v);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null || value.isBlank() ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
