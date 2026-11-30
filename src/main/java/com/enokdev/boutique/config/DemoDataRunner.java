package com.enokdev.boutique.config;

import com.enokdev.boutique.service.DemoDataService;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Applique au démarrage la bascule des données de démonstration (issue #19 — F14).
 *
 * <ul>
 *   <li>{@code BOUTIQUE_DEMO_DATA=true} → charge le jeu de démo (idempotent) ;</li>
 *   <li>non définie / {@code false} (défaut OFF) → efface le jeu de démo s'il
 *       est présent, pour laisser la base propre avant la mise en production.</li>
 * </ul>
 *
 * <p>Encadré par un try/catch comme {@link ClientMigrationRunner} : un échec ne
 * doit jamais empêcher le démarrage de l'application.</p>
 */
@Component
@RequiredArgsConstructor
public class DemoDataRunner {

    private static final Logger log = LogManager.getLogger(DemoDataRunner.class);

    private final DemoDataService demoDataService;

    @EventListener(ContextRefreshedEvent.class)
    public void onStartup() {
        try {
            if (DemoDataToggle.estActiveDansEnvironnement()) {
                int semees = demoDataService.chargerDonneesDemo();
                if (semees > 0) {
                    log.info("Démarrage : {} ligne(s) de démonstration chargée(s) "
                            + "({}=true).", semees, DemoDataToggle.CLE);
                }
            } else {
                int supprimees = demoDataService.effacerDonneesDemo();
                if (supprimees > 0) {
                    log.info("Démarrage : {} ligne(s) de démonstration effacée(s) "
                            + "({} désactivée).", supprimees, DemoDataToggle.CLE);
                }
            }
        } catch (Exception e) {
            // Non bloquant : on journalise et on laisse l'application démarrer.
            log.error("Échec de la bascule des données de démonstration au démarrage (ignoré).", e);
        }
    }
}