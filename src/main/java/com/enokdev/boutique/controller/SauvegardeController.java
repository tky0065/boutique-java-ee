package com.enokdev.boutique.controller;

import com.enokdev.boutique.backup.BackupInfo;
import com.enokdev.boutique.backup.BackupService;
import com.enokdev.boutique.model.Utilisateur;
import com.enokdev.boutique.utils.RequiredRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Page d'administration des sauvegardes (ADMIN) : liste les sauvegardes
 * disponibles, affiche l'avertissement si le dossier de copie externe est
 * configuré mais absent, et permet de déclencher une sauvegarde manuelle.
 *
 * <p>La <em>restauration</em> ne se fait pas à chaud (le fichier H2 est ouvert
 * par l'application) : elle passe par la commande {@code restore-boutique.bat}
 * / la CLI, application arrêtée. La page rappelle la procédure.</p>
 */
@Controller
@RequestMapping("/sauvegardes")
@RequiredRole(Utilisateur.Role.ADMIN)
@RequiredArgsConstructor
public class SauvegardeController {

    private static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final BackupService backupService;

    @GetMapping
    public String index(Model model) {
        model.addAttribute("actif", backupService.isActive());
        try {
            model.addAttribute("backups", toRows(backupService.listBackups()));
            backupService.externalWarning().ifPresent(w -> model.addAttribute("warning", w));
        } catch (RuntimeException e) {
            model.addAttribute("backups", java.util.List.of());
            model.addAttribute("error", "Impossible de lister les sauvegardes : " + e.getMessage());
        }
        return "sauvegardes/sauvegardes";
    }

    @PostMapping("/executer")
    public String sauvegarderMaintenant(RedirectAttributes redirectAttributes) {
        Optional<BackupInfo> info = backupService.performBackupNow();
        if (info.isPresent()) {
            redirectAttributes.addFlashAttribute("success",
                    "Sauvegarde créée : " + info.get().fileName());
        } else {
            redirectAttributes.addFlashAttribute("warning",
                    "Aucune sauvegarde créée (base introuvable ou sauvegardes désactivées).");
        }
        return "redirect:/sauvegardes";
    }

    /** Transforme les sauvegardes en lignes affichables (EL lit des Map/getters). */
    private List<Map<String, Object>> toRows(List<BackupInfo> backups) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BackupInfo b : backups) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("fileName", b.fileName());
            row.put("dateHeure", DISPLAY.format(b.createdAt()));
            row.put("tailleKo", Math.max(1, b.sizeBytes() / 1024));
            rows.add(row);
        }
        return rows;
    }
}
